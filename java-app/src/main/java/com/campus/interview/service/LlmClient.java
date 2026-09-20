package com.campus.interview.service;

import com.campus.interview.config.AppProperties;
import com.campus.interview.model.SlotValue;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LLM 客户端：调用 OpenAI 兼容 Chat Completions API（对应 Python 版 llm_client.py）。
 * 未配置 API Key 时所有方法安全降级（返回空串/空对象），访谈流程走本地规则。
 */
@Service
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final AppProperties props;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public LlmClient(AppProperties props, ObjectMapper objectMapper) {
        this.props = props;
        this.objectMapper = objectMapper;
        AppProperties.Llm llm = props.getLlm();
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(llm.getBaseUrl())
                .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {{
                    setConnectTimeout(Duration.ofSeconds(10));
                    setReadTimeout(Duration.ofSeconds((int) Math.max(1, llm.getTimeoutSeconds())));
                }});
        if (llm.getApiKey() != null && !llm.getApiKey().isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + llm.getApiKey());
        }
        this.restClient = builder.build();
    }

    public boolean isConfigured() {
        String key = props.getLlm().getApiKey();
        return key != null && !key.isBlank();
    }

    /** 发送对话请求，失败时返回空字符串（与 Python 版一致）。 */
    public String chat(List<Map<String, String>> messages, double temperature) {
        if (!isConfigured()) {
            return "";
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.getLlm().getModel());
            body.put("messages", messages);
            body.put("temperature", temperature);

            JsonNode response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                return "";
            }
            JsonNode choices = response.path("choices");
            if (choices.isArray() && !choices.isEmpty()) {
                return choices.get(0).path("message").path("content").asText("");
            }
            return "";
        } catch (Exception e) {
            log.error("LLM调用失败: {}: {}. base_url={}, model={}. 请检查网络、代理/防火墙、API Key 与 LLM_BASE_URL 是否可达。",
                    e.getClass().getSimpleName(), e.getMessage(), props.getLlm().getBaseUrl(), props.getLlm().getModel());
            return "";
        }
    }

    /** 从模型回复中提取 JSON 对象，兼容 ```json ... ``` 包裹。 */
    public Map<String, Object> extractJson(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String content = text.trim();
        Map<String, Object> direct = tryParse(content);
        if (direct != null) {
            return direct;
        }
        if (content.contains("```")) {
            int start = content.indexOf('{');
            int end = content.lastIndexOf('}');
            if (start != -1 && end > start) {
                return tryParse(content.substring(start, end + 1));
            }
        }
        return null;
    }

    private Map<String, Object> tryParse(String json) {
        try {
            return objectMapper.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            return null;
        }
    }

    /** 评估回答质量与相关性（对应 Python 版 assess_response）。 */
    @SuppressWarnings("unchecked")
    public Map<String, Object> assessResponse(String question, String userInput, List<String> followupTriggers) {
        String prompt = """
                你是访谈质量评估器。请判断用户回答是否和当前问题相关、是否充分、是否需要追问。

                判定要点（非常重要）：
                1) 只要用户明确表达了态度或结论（如“有点贵”“还可以”“能接受”），通常视为 is_sufficient=true。
                2) 不要因为“缺少非常细节”就判定不充分；访谈是轻量对话。
                3) 如果命中追问触发词（如“贵”“不好吃”），优先 need_followup=true，而不是反复原题重问。
                4) 只有明显跑题时，is_relevant=false。

                当前问题：%s
                用户回答：%s
                追问触发词：%s

                仅返回 JSON：
                {
                  "is_relevant": true/false,
                  "is_sufficient": true/false,
                  "need_followup": true/false,
                  "extracted": "可用于报告的简短关键信息，没有则空字符串",
                  "reason": "一句简短原因",
                  "redirect_message": "若跑题，用一句礼貌拉回主线的话；否则空字符串"
                }
                """.formatted(question, userInput, followupTriggers);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是严格的JSON输出助手，不要输出任何JSON以外内容。"));
        messages.add(Map.of("role", "user", "content", prompt));
        String response = chat(messages, 0.2);
        return extractJson(response);
    }

    /** 根据访谈数据生成分析报告段落（对应 Python 版 generate_report）。 */
    public String generateAnalysis(String scenarioType, Map<String, SlotValue> slotsCollected,
                                   List<Map<String, String>> conversationHistory) {
        String prompt = """
                请根据以下访谈数据，生成一份结构化的消费满意度调研报告。

                场景类型：%s
                收集到的反馈：
                %s

                对话历史摘要：
                %s

                请按以下格式输出Markdown报告：
                ## 调研概览
                ### 基本信息
                - 调研场景：[场景名称]
                - 完成时间：[时间]

                ## 满意度分析
                ### 各维度反馈详情
                [逐条列出各槽位的反馈和追问内容]

                ## 核心问题总结
                [总结3-5个关键问题]

                ## 改进建议
                [针对每个问题提出具体建议]
                """.formatted(scenarioType, formatSlots(slotsCollected), formatHistory(conversationHistory));

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是一个专业的数据分析报告生成助手。"));
        messages.add(Map.of("role", "user", "content", prompt));
        return chat(messages, 0.7);
    }

    /** 多份报告汇总为总结报告（对应 Python 版 generate_summary_report）。 */
    public String summarizeReports(String mergedContent, String title) {
        String prompt = """
                请基于以下多份访谈报告内容，生成一份结构化中文总结报告（Markdown）：

                要求：
                1. 给出总体满意度倾向
                2. 提炼高频问题（按主题归类）
                3. 对问题给出可执行改进建议
                4. 给出优先级（高/中/低）与原因
                5. 最后补充“下一步调研建议”

                输出标题使用：# %s

                原始材料：
                %s
                """.formatted(title, mergedContent);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是专业的商户经营分析顾问，擅长多份用户访谈归纳总结。"));
        messages.add(Map.of("role", "user", "content", prompt));
        return chat(messages, 0.4);
    }

    private String formatSlots(Map<String, SlotValue> slots) {
        if (slots == null || slots.isEmpty()) {
            return "暂无详细反馈";
        }
        StringBuilder sb = new StringBuilder();
        slots.forEach((name, value) -> {
            sb.append("- ").append(name).append(": ").append(value == null ? "" : value.getRawResponse()).append('\n');
            if (value != null && value.getExtractedValue() != null && !value.getExtractedValue().isBlank()) {
                sb.append("  提炼: ").append(value.getExtractedValue()).append('\n');
            }
        });
        return sb.toString();
    }

    private String formatHistory(List<Map<String, String>> history) {
        if (history == null || history.isEmpty()) {
            return "暂无对话记录";
        }
        StringBuilder sb = new StringBuilder();
        history.subList(Math.max(0, history.size() - 6), history.size()).forEach(msg -> {
            String role = "user".equals(msg.get("role")) ? "用户" : "助手";
            String content = msg.getOrDefault("content", "");
            if (content.length() > 100) {
                content = content.substring(0, 100);
            }
            sb.append(role).append(": ").append(content).append('\n');
        });
        return sb.toString();
    }
}
