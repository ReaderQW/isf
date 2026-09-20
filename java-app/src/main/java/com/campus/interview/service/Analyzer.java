package com.campus.interview.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 回答分析器：无效输入过滤、槽位评估兜底规则、确认判定（对应 Python 版 analyzer.py）。
 */
@Service
public class Analyzer {

    private static final Logger log = org.slf4j.LoggerFactory.getLogger(Analyzer.class);

    private final LlmClient llmClient;

    private static final List<String> INVALID_TOKENS = List.of(
            "傻", "蠢", "垃圾", "去死", "废物", "脑残", "滚", "你妈", "操", "妈的", "艹",
            "sb", "s b", "nmsl", "fuck", "shit");

    private static final Set<String> EXACT_INVALID = Set.of("...", "。", "？", "-", "无", "不知道", "不清楚");

    private static final Pattern REPEAT_PATTERN = Pattern.compile("([a-zA-Z\\u4e00-\\u9fa5])\\1{4,}");

    private static final List<String> OFF_TOPIC_PATTERNS = List.of("你是谁", "你哪位", "你是?", "你是谁啊", "在吗", "hello", "hi");

    private static final Set<String> INSUFFICIENT_ANSWERS = Set.of("行", "还行", "一般", "不知道");

    private static final List<String> NEGATIVE_WORDS = List.of("差", "烂", "失望", "不行", "糟糕", "后悔");

    private static final List<String> KEY_CUES = List.of(
            "贵", "便宜", "合理", "能接受", "还可以", "一般", "不好", "好吃", "太久", "排队", "缺货", "服务",
            "相比", "比", "因为", "尤其", "窗口", "档口");

    private static final List<String> POSITIVE_PATTERNS = List.of("是", "对", "确认", "没问题", "可以", "同意", "准确", "正确");

    private static final List<String> NEGATIVE_PATTERNS = List.of("不是", "不对", "有误", "不准确", "不太对", "不完全", "需要修改", "要补充");

    public Analyzer(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    /** 过滤辱骂、无意义刷屏和明显无效输入。 */
    public boolean isInvalidText(String userInput) {
        String text = userInput == null ? "" : userInput.strip().toLowerCase();
        if (text.isEmpty()) {
            return true;
        }
        if (EXACT_INVALID.contains(text)) {
            return true;
        }
        if (REPEAT_PATTERN.matcher(text).matches()) {
            return true;
        }
        for (String token : INVALID_TOKENS) {
            if (text.contains(token)) {
                return true;
            }
        }
        return false;
    }

    /** 判断是否需要追问（触发词或负面情绪词）。 */
    public boolean needsFollowup(String userInput, List<String> triggers) {
        String text = userInput == null ? "" : userInput;
        if (triggers != null) {
            for (String trigger : triggers) {
                if (text.contains(trigger)) {
                    return true;
                }
            }
        }
        for (String word : NEGATIVE_WORDS) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** 从用户输入中提取关键信息（对应 Python 版 extract_key_info 的关键词映射）。 */
    public String extractKeyInfo(String userInput, String slotName) {
        String text = userInput == null ? "" : userInput;
        if ("price_satisfaction".equals(slotName)) {
            if (text.contains("满意")) return "满意";
            if (text.contains("贵")) return "认为价格偏高";
            if (text.contains("便宜")) return "认为价格实惠";
            if (text.contains("合理")) return "认为价格合理";
        }
        if ("taste_satisfaction".equals(slotName)) {
            if (text.contains("好吃")) return "满意口味";
            if (text.contains("不好吃")) return "不满意口味";
            if (text.contains("一般")) return "口味一般";
        }
        return null;
    }

    /**
     * 评估当前槽位回答是否相关、是否充分、是否需要追问。
     * 返回 Map 的键与 Python 版一致：is_relevant / is_sufficient / need_followup / extracted /
     * reason / redirect_message / followup_question（可选）。
     */
    public Map<String, Object> assessSlotResponse(String userInput, Map<String, Object> slot) {
        String question = str(slot.get("question"));
        String followupQuestion = str(slot.get("followup_question"));
        List<String> triggers = triggersOf(slot);

        // 优先使用 LLM 判断，失败后自动回退到规则。
        Map<String, Object> llmResult = llmClient.assessResponse(question, userInput, triggers);
        if (llmResult != null) {
            String text = userInput == null ? "" : userInput.strip();
            Map<String, Object> normalized = new java.util.LinkedHashMap<>();
            normalized.put("is_relevant", asBool(llmResult.get("is_relevant"), true));
            normalized.put("is_sufficient", asBool(llmResult.get("is_sufficient"), true));
            normalized.put("need_followup", asBool(llmResult.get("need_followup"), false));
            String extracted = str(llmResult.get("extracted")).strip();
            normalized.put("extracted", extracted.isEmpty() ? null : extracted);
            normalized.put("reason", str(llmResult.get("reason")).strip());
            normalized.put("redirect_message", str(llmResult.get("redirect_message")).strip());

            // 宽松修正：明确给出态度/比较/原因的一句话就视为充分
            if (text.length() >= 8) {
                for (String cue : KEY_CUES) {
                    if (text.contains(cue)) {
                        normalized.put("is_sufficient", true);
                        break;
                    }
                }
            }

            // 触发词命中时优先走追问，不要一直原题重问
            boolean triggerHit = false;
            if (triggers != null) {
                for (String t : triggers) {
                    if (!t.isEmpty() && text.contains(t)) {
                        triggerHit = true;
                        break;
                    }
                }
            }
            if (triggerHit && followupQuestion != null && !followupQuestion.isEmpty()) {
                normalized.put("need_followup", true);
            }
            if (Boolean.TRUE.equals(normalized.get("need_followup")) && followupQuestion != null && !followupQuestion.isEmpty()) {
                normalized.put("followup_question", followupQuestion);
            }
            return normalized;
        }

        // 规则兜底
        log.debug("LLM 不可用，使用规则兜底评估槽位回答");
        String text = userInput == null ? "" : userInput.strip();
        String lower = text.toLowerCase();
        boolean offTopic = false;
        for (String p : OFF_TOPIC_PATTERNS) {
            if (lower.contains(p.toLowerCase())) {
                offTopic = true;
                break;
            }
        }
        boolean sufficient = text.length() >= 5 && !INSUFFICIENT_ANSWERS.contains(text);
        boolean followup = needsFollowup(userInput, triggers);

        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("is_relevant", !offTopic);
        result.put("is_sufficient", sufficient);
        result.put("need_followup", followup);
        result.put("extracted", extractKeyInfo(userInput, str(slot.get("name"))));
        result.put("reason", (!sufficient || offTopic) ? "回答还不够具体" : "");
        result.put("redirect_message", "我是校园消费调研助手，我们继续当前问题～");
        result.put("followup_question", (followup && followupQuestion != null && !followupQuestion.isEmpty()) ? followupQuestion : "");
        return result;
    }

    public boolean isConfirmationPositive(String userInput) {
        String text = userInput == null ? "" : userInput.strip();
        for (String p : POSITIVE_PATTERNS) {
            if (text.contains(p)) {
                return true;
            }
        }
        return false;
    }

    public boolean isConfirmationNegative(String userInput) {
        String text = userInput == null ? "" : userInput.strip();
        for (String p : NEGATIVE_PATTERNS) {
            if (text.contains(p)) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private List<String> triggersOf(Map<String, Object> slot) {
        Object value = slot.get("followup_trigger");
        if (value instanceof List<?> list) {
            return (List<String>) list;
        }
        return List.of();
    }

    private String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private boolean asBool(Object value, boolean defaultValue) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof String s) {
            return Boolean.parseBoolean(s);
        }
        return defaultValue;
    }
}
