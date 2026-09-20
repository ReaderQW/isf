package com.campus.interview.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 单个槽位的采集结果（对应 Python 版 SlotValue）。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SlotValue {

    @JsonProperty("slot_name")
    private String slotName;

    @JsonProperty("raw_response")
    private String rawResponse;

    @JsonProperty("extracted_value")
    private String extractedValue;

    @JsonProperty("need_followup")
    private boolean needFollowup;

    @JsonProperty("followup_asked")
    private boolean followupAsked;

    public SlotValue() {
    }

    public SlotValue(String slotName, String rawResponse) {
        this.slotName = slotName;
        this.rawResponse = rawResponse;
    }

    public String getSlotName() {
        return slotName;
    }

    public void setSlotName(String slotName) {
        this.slotName = slotName;
    }

    public String getRawResponse() {
        return rawResponse;
    }

    public void setRawResponse(String rawResponse) {
        this.rawResponse = rawResponse;
    }

    public String getExtractedValue() {
        return extractedValue;
    }

    public void setExtractedValue(String extractedValue) {
        this.extractedValue = extractedValue;
    }

    public boolean isNeedFollowup() {
        return needFollowup;
    }

    public void setNeedFollowup(boolean needFollowup) {
        this.needFollowup = needFollowup;
    }

    public boolean isFollowupAsked() {
        return followupAsked;
    }

    public void setFollowupAsked(boolean followupAsked) {
        this.followupAsked = followupAsked;
    }
}
