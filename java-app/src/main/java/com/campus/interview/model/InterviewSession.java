package com.campus.interview.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 访谈会话（对应 Python 版 InterviewSession）。
 * JSON 字段名与 Python 版完全一致，data/sessions/*.json 可直接互换。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InterviewSession {

    @JsonProperty("session_id")
    private String sessionId;

    @JsonProperty("scenario_type")
    private String scenarioType;

    @JsonProperty("shop_name")
    private String shopName;

    @JsonProperty("start_time")
    private LocalDateTime startTime = LocalDateTime.now();

    @JsonProperty("end_time")
    private LocalDateTime endTime;

    @JsonProperty("state")
    private InterviewState state = InterviewState.GREETING;

    @JsonProperty("current_slot_index")
    private int currentSlotIndex;

    @JsonProperty("slots_collected")
    private Map<String, SlotValue> slotsCollected = new LinkedHashMap<>();

    @JsonProperty("slot_retry_counts")
    private Map<String, Integer> slotRetryCounts = new LinkedHashMap<>();

    @JsonProperty("conversation_history")
    private List<Map<String, String>> conversationHistory = new ArrayList<>();

    @JsonProperty("confirmation_summary")
    private String confirmationSummary;

    @JsonProperty("awaiting_correction")
    private boolean awaitingCorrection;

    @JsonProperty("correction_notes")
    private List<String> correctionNotes = new ArrayList<>();

    @JsonProperty("invalid_input_count")
    private int invalidInputCount;

    @JsonProperty("report_id")
    private String reportId;

    @JsonProperty("is_complete")
    private boolean complete;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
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

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public InterviewState getState() {
        return state;
    }

    public void setState(InterviewState state) {
        this.state = state;
    }

    public int getCurrentSlotIndex() {
        return currentSlotIndex;
    }

    public void setCurrentSlotIndex(int currentSlotIndex) {
        this.currentSlotIndex = currentSlotIndex;
    }

    public Map<String, SlotValue> getSlotsCollected() {
        return slotsCollected;
    }

    public void setSlotsCollected(Map<String, SlotValue> slotsCollected) {
        this.slotsCollected = slotsCollected;
    }

    public Map<String, Integer> getSlotRetryCounts() {
        return slotRetryCounts;
    }

    public void setSlotRetryCounts(Map<String, Integer> slotRetryCounts) {
        this.slotRetryCounts = slotRetryCounts;
    }

    public List<Map<String, String>> getConversationHistory() {
        return conversationHistory;
    }

    public void setConversationHistory(List<Map<String, String>> conversationHistory) {
        this.conversationHistory = conversationHistory;
    }

    public String getConfirmationSummary() {
        return confirmationSummary;
    }

    public void setConfirmationSummary(String confirmationSummary) {
        this.confirmationSummary = confirmationSummary;
    }

    public boolean isAwaitingCorrection() {
        return awaitingCorrection;
    }

    public void setAwaitingCorrection(boolean awaitingCorrection) {
        this.awaitingCorrection = awaitingCorrection;
    }

    public List<String> getCorrectionNotes() {
        return correctionNotes;
    }

    public void setCorrectionNotes(List<String> correctionNotes) {
        this.correctionNotes = correctionNotes;
    }

    public int getInvalidInputCount() {
        return invalidInputCount;
    }

    public void setInvalidInputCount(int invalidInputCount) {
        this.invalidInputCount = invalidInputCount;
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public boolean isComplete() {
        return complete;
    }

    public void setComplete(boolean complete) {
        this.complete = complete;
    }
}
