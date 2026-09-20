package com.campus.interview.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 报告记录（对应 Python 版 ReportRecord）。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReportRecord {

    @JsonProperty("report_id")
    private String reportId;

    /** "base" 或 "summary" */
    @JsonProperty("report_type")
    private String reportType;

    @JsonProperty("display_name")
    private String displayName;

    @JsonProperty("scenario_type")
    private String scenarioType;

    @JsonProperty("shop_name")
    private String shopName;

    @JsonProperty("session_id")
    private String sessionId;

    @JsonProperty("source_report_ids")
    private List<String> sourceReportIds = new ArrayList<>();

    @JsonProperty("content_markdown")
    private String contentMarkdown;

    @JsonProperty("created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @JsonProperty("updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isBase() {
        return "base".equals(reportType);
    }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public String getTypeLabel() {
        return isBase() ? "普通报告" : "总结报告";
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getReportType() {
        return reportType;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getScenarioType() {
        return scenarioType;
    }

    public void setScenarioType(String scenarioType) {
        this.scenarioType = scenarioType;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public List<String> getSourceReportIds() {
        return sourceReportIds;
    }

    public void setSourceReportIds(List<String> sourceReportIds) {
        this.sourceReportIds = sourceReportIds;
    }

    public String getContentMarkdown() {
        return contentMarkdown;
    }

    public void setContentMarkdown(String contentMarkdown) {
        this.contentMarkdown = contentMarkdown;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
