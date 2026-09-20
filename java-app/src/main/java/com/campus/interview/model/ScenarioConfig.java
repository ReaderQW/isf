package com.campus.interview.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 场景配置（对应 Python 版 ScenarioConfig，直接反序列化 config/scenarios/*.json）。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ScenarioConfig {

    @JsonProperty("scenario_name")
    private String scenarioName;

    @JsonProperty("scenario_type")
    private String scenarioType;

    @JsonProperty("greeting")
    private String greeting;

    @JsonProperty("farewell")
    private String farewell;

    @JsonProperty("shop_options")
    private List<String> shopOptions = new ArrayList<>();

    /** 槽位定义保持原始 JSON 结构（name/question/followup_trigger/followup_question...） */
    @JsonProperty("slots")
    private List<Map<String, Object>> slots = new ArrayList<>();

    public String getScenarioName() {
        return scenarioName;
    }

    public void setScenarioName(String scenarioName) {
        this.scenarioName = scenarioName;
    }

    public String getScenarioType() {
        return scenarioType;
    }

    public void setScenarioType(String scenarioType) {
        this.scenarioType = scenarioType;
    }

    public String getGreeting() {
        return greeting;
    }

    public void setGreeting(String greeting) {
        this.greeting = greeting;
    }

    public String getFarewell() {
        return farewell;
    }

    public void setFarewell(String farewell) {
        this.farewell = farewell;
    }

    public List<String> getShopOptions() {
        return shopOptions;
    }

    public void setShopOptions(List<String> shopOptions) {
        this.shopOptions = shopOptions;
    }

    public List<Map<String, Object>> getSlots() {
        return slots;
    }

    public void setSlots(List<Map<String, Object>> slots) {
        this.slots = slots;
    }
}
