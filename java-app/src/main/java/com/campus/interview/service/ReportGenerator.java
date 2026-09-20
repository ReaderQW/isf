package com.campus.interview.service;

import com.campus.interview.model.InterviewSession;
import com.campus.interview.model.ScenarioConfig;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 报告生成器（对应 Python 版 report.py 的 ReportGenerator）。
 */
@Service
public class ReportGenerator {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final LlmClient llmClient;

    public ReportGenerator(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    /** 生成单次访谈的 Markdown 报告。 */
    public String generateReport(InterviewSession session, ScenarioConfig config) {
        StringBuilder report = new StringBuilder();
        report.append("# 消费满意度调研报告\n\n")
                .append("## 基本信息\n\n")
                .append("| 项目 | 内容 |\n")
                .append("|------|------|\n")
                .append("| 调研场景 | ").append(config.getScenarioName()).append(" |\n")
                .append("| 具体店铺 | ").append(session.getShopName() == null ? "未指定" : session.getShopName()).append(" |\n")
                .append("| 会话ID | ").append(session.getSessionId()).append(" |\n")
                .append("| 开始时间 | ").append(session.getStartTime() == null ? "" : TS.format(session.getStartTime())).append(" |\n")
                .append("| 完成时间 | ").append(session.getEndTime() == null ? "进行中" : TS.format(session.getEndTime())).append(" |\n")
                .append("| 无效输入过滤次数 | ").append(session.getInvalidInputCount()).append(" |\n")
                .append("| 访谈状态 | ").append(session.isComplete() ? "已完成" : "未完成").append(" |\n\n")
                .append("## 反馈详情\n\n");

        session.getSlotsCollected().forEach((slotName, slotValue) -> {
            report.append("### ").append(slotName).append("\n\n")
                    .append("- **原始回答**: ").append(slotValue.getRawResponse()).append('\n');
            if (slotValue.getExtractedValue() != null) {
                report.append("- **关键信息**: ").append(slotValue.getExtractedValue()).append('\n');
            }
            if (slotValue.isNeedFollowup()) {
                report.append("- **已追问**: 是\n");
            }
            report.append('\n');
        });

        if (session.getConfirmationSummary() != null) {
            report.append("## 结束前观点确认\n\n")
                    .append(session.getConfirmationSummary()).append("\n\n");
        }

        if (!session.getCorrectionNotes().isEmpty()) {
            report.append("## 用户补充说明\n\n");
            session.getCorrectionNotes().forEach(note -> report.append("- ").append(note).append('\n'));
            report.append('\n');
        }

        report.append("## 对话摘要\n\n");
        session.getConversationHistory().forEach(msg -> {
            String role = "user".equals(msg.get("role")) ? "**用户**" : "**助手**";
            report.append(role).append(": ").append(msg.get("content")).append("\n\n");
        });

        // 使用LLM生成分析建议
        if (session.isComplete()) {
            String analysis = llmClient.generateAnalysis(
                    session.getScenarioType(), session.getSlotsCollected(), session.getConversationHistory());
            report.append("\n## AI分析建议\n\n")
                    .append(analysis == null || analysis.isEmpty()
                            ? "AI 分析暂时不可用，请检查 LLM 配置后重试。"
                            : analysis);
        }
        return report.toString();
    }

    /** 将多份访谈报告汇总为一份总结报告。 */
    public String generateSummaryReport(List<String> reportContents, String title) {
        if (reportContents == null || reportContents.isEmpty()) {
            return "# " + title + "\n\n暂无可汇总的报告内容。";
        }
        String merged = String.join("\n\n---\n\n",
                reportContents.subList(0, Math.min(30, reportContents.size())));
        String content = llmClient.summarizeReports(merged, title);
        if (content == null || content.isEmpty()) {
            return "# " + title + "\n\nAI 总结暂时不可用，请稍后重试。";
        }
        return content;
    }
}
