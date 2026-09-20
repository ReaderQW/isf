package com.campus.interview.service;

import com.campus.interview.model.InterviewSession;
import com.campus.interview.model.InterviewState;
import com.campus.interview.model.ScenarioConfig;
import com.campus.interview.model.SlotValue;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 访谈状态机（对应 Python 版 controller.py）：
 * 开场白 → 逐槽位提问 → （按需追问）→ 观点确认 → 告别。
 */
@Service
public class InterviewEngine {

    private final Analyzer analyzer;

    public InterviewEngine(Analyzer analyzer) {
        this.analyzer = analyzer;
    }

    /** process_response 的返回结果。 */
    public static class ProcessResult {
        private String nextQuestion;
        private boolean slotUpdated;
        private boolean needFollowup;
        private boolean invalid;

        public static ProcessResult of(String nextQuestion) {
            ProcessResult r = new ProcessResult();
            r.nextQuestion = nextQuestion;
            return r;
        }

        public String getNextQuestion() {
            return nextQuestion;
        }

        public void setNextQuestion(String nextQuestion) {
            this.nextQuestion = nextQuestion;
        }

        public boolean isSlotUpdated() {
            return slotUpdated;
        }

        public void setSlotUpdated(boolean slotUpdated) {
            this.slotUpdated = slotUpdated;
        }

        public boolean isNeedFollowup() {
            return needFollowup;
        }

        public void setNeedFollowup(boolean needFollowup) {
            this.needFollowup = needFollowup;
        }

        public boolean isInvalid() {
            return invalid;
        }

        public void setInvalid(boolean invalid) {
            this.invalid = invalid;
        }
    }

    /** 根据当前状态获取下一个问题。 */
    public String getNextQuestion(InterviewSession session, ScenarioConfig config) {
        switch (session.getState()) {
            case GREETING -> {
                session.setState(InterviewState.ASKING);
                return config.getGreeting();
            }
            case ASKING -> {
                if (session.getCurrentSlotIndex() < config.getSlots().size()) {
                    Map<String, Object> slot = config.getSlots().get(session.getCurrentSlotIndex());
                    return str(slot.get("question"));
                }
                session.setState(InterviewState.CONFIRMING);
                session.setConfirmationSummary(buildConfirmationSummary(session, config));
                return buildConfirmationPrompt(session.getConfirmationSummary());
            }
            case FOLLOWUP -> {
                if (session.getCurrentSlotIndex() < config.getSlots().size()) {
                    Map<String, Object> slot = config.getSlots().get(session.getCurrentSlotIndex());
                    return str(slot.get("followup_question"));
                }
                return null;
            }
            case CONFIRMING -> {
                if (session.getConfirmationSummary() == null) {
                    session.setConfirmationSummary(buildConfirmationSummary(session, config));
                }
                return buildConfirmationPrompt(session.getConfirmationSummary());
            }
            case COMPLETED -> {
                session.setState(InterviewState.FAREWELL);
                return config.getFarewell();
            }
            default -> {
                return null;
            }
        }
    }

    /** 处理用户响应，推进状态机。 */
    public ProcessResult processResponse(InterviewSession session, ScenarioConfig config, String userInput) {
        ProcessResult result = new ProcessResult();

        // 自动过滤辱骂与无效输入（与 Python 版一致：提前返回，不写入对话历史）
        if (analyzer.isInvalidText(userInput)) {
            session.setInvalidInputCount(session.getInvalidInputCount() + 1);
            result.setInvalid(true);
            result.setNextQuestion("我先帮你过滤了这条无效内容。为了保证访谈质量，请用文明且具体的描述再回答一次。");
            return result;
        }

        // 保存对话历史
        Map<String, String> userMsg = new LinkedHashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userInput);
        session.getConversationHistory().add(userMsg);

        switch (session.getState()) {
            case ASKING -> handleAsking(session, config, userInput, result);
            case FOLLOWUP -> handleFollowup(session, config, userInput, result);
            case CONFIRMING -> handleConfirming(session, config, userInput, result);
            case COMPLETED -> {
                session.setComplete(true);
                result.setNextQuestion(getNextQuestion(session, config));
            }
            default -> {
            }
        }

        if (result.getNextQuestion() != null) {
            appendAssistantMessage(session, result.getNextQuestion());
        }
        return result;
    }

    private void handleAsking(InterviewSession session, ScenarioConfig config, String userInput, ProcessResult result) {
        Map<String, Object> currentSlot = config.getSlots().get(session.getCurrentSlotIndex());
        String slotName = str(currentSlot.get("name"));
        int retryCount = session.getSlotRetryCounts().getOrDefault(slotName, 0);

        Map<String, Object> assessment = analyzer.assessSlotResponse(userInput, currentSlot);
        if (!asBool(assessment.get("is_relevant"), true)) {
            String redirect = str(assessment.get("redirect_message"));
            if (redirect.isEmpty()) {
                redirect = "我是校园消费调研助手，我们继续当前问题～";
            }
            result.setNextQuestion(redirect + "\n\n" + str(currentSlot.get("question")));
            return;
        }

        // 存储原始回答
        SlotValue slotValue = new SlotValue(slotName, userInput);
        String extracted = str(assessment.get("extracted"));
        if (!extracted.isEmpty()) {
            slotValue.setExtractedValue(extracted);
        }

        boolean needFollowup = asBool(assessment.get("need_followup"), false);
        String followupQuestion = str(currentSlot.get("followup_question"));

        if (needFollowup && !followupQuestion.isEmpty()) {
            session.getSlotRetryCounts().put(slotName, 0);
            slotValue.setNeedFollowup(true);
            session.getSlotsCollected().put(slotName, slotValue);
            session.setState(InterviewState.FOLLOWUP);
            result.setNeedFollowup(true);
            result.setNextQuestion(followupQuestion);
            return;
        }

        // 不充分时最多只要求补充一次，避免用户被卡死在单题
        if (!asBool(assessment.get("is_sufficient"), true) && retryCount < 1) {
            session.getSlotRetryCounts().put(slotName, retryCount + 1);
            result.setNextQuestion("收到，你可以再补充一句简短原因吗？\n\n" + str(currentSlot.get("question")));
            return;
        }

        if (slotValue.getExtractedValue() == null) {
            String keyInfo = analyzer.extractKeyInfo(userInput, slotName);
            if (keyInfo != null) {
                slotValue.setExtractedValue(keyInfo);
            }
        }

        session.getSlotRetryCounts().put(slotName, 0);
        session.getSlotsCollected().put(slotName, slotValue);
        session.setCurrentSlotIndex(session.getCurrentSlotIndex() + 1);
        result.setSlotUpdated(true);
        result.setNextQuestion(getNextQuestion(session, config));
    }

    private void handleFollowup(InterviewSession session, ScenarioConfig config, String userInput, ProcessResult result) {
        Map<String, Object> currentSlot = config.getSlots().get(session.getCurrentSlotIndex());
        String slotName = str(currentSlot.get("name"));

        SlotValue slotValue = session.getSlotsCollected().get(slotName);
        if (slotValue != null) {
            slotValue.setExtractedValue(userInput);
            slotValue.setFollowupAsked(true);
        }

        // 移动到下一个槽位
        session.setCurrentSlotIndex(session.getCurrentSlotIndex() + 1);
        session.setState(InterviewState.ASKING);
        result.setNextQuestion(getNextQuestion(session, config));
    }

    private void handleConfirming(InterviewSession session, ScenarioConfig config, String userInput, ProcessResult result) {
        if (session.isAwaitingCorrection()) {
            session.getCorrectionNotes().add(userInput);
            session.setAwaitingCorrection(false);
            session.setConfirmationSummary(buildConfirmationSummary(session, config));
            result.setNextQuestion("已记录你的补充。\n\n" + buildConfirmationPrompt(session.getConfirmationSummary()));
            return;
        }
        if (analyzer.isConfirmationPositive(userInput)) {
            session.setComplete(true);
            session.setState(InterviewState.COMPLETED);
            result.setNextQuestion(getNextQuestion(session, config));
        } else if (analyzer.isConfirmationNegative(userInput)) {
            session.setAwaitingCorrection(true);
            result.setNextQuestion("收到，请告诉我哪些观点需要修改或补充，我会更新摘要后再次请你确认。");
        } else {
            result.setNextQuestion("如果你确认摘要准确，请回复“确认”；如果需要修改，请回复“需要修改”。");
        }
    }

    private String buildConfirmationSummary(InterviewSession session, ScenarioConfig config) {
        StringBuilder sb = new StringBuilder("### 观点确认摘要");
        List<Map<String, Object>> slots = config.getSlots();
        for (int i = 0; i < slots.size(); i++) {
            Map<String, Object> slot = slots.get(i);
            String slotName = str(slot.get("name"));
            String question = slot.get("question") == null ? slotName : str(slot.get("question"));
            SlotValue slotValue = session.getSlotsCollected().get(slotName);
            String answer;
            if (slotValue != null && slotValue.getExtractedValue() != null && !slotValue.getExtractedValue().isEmpty()) {
                answer = slotValue.getExtractedValue();
            } else if (slotValue != null) {
                answer = slotValue.getRawResponse();
            } else {
                answer = "（未采集）";
            }
            sb.append('\n').append(i + 1).append(". ").append(question).append("：").append(answer);
        }

        if (!session.getCorrectionNotes().isEmpty()) {
            sb.append("\n\n补充说明：");
            List<String> notes = session.getCorrectionNotes();
            notes.subList(Math.max(0, notes.size() - 3), notes.size())
                    .forEach(note -> sb.append('\n').append("- ").append(note));
        }
        return sb.toString();
    }

    private String buildConfirmationPrompt(String summary) {
        return summary + "\n\n"
                + "请确认以上总结是否准确。\n"
                + "- 回复“确认”结束访谈\n"
                + "- 回复“需要修改”补充观点";
    }

    private void appendAssistantMessage(InterviewSession session, String content) {
        Map<String, String> msg = new LinkedHashMap<>();
        msg.put("role", "assistant");
        msg.put("content", content);
        session.getConversationHistory().add(msg);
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
