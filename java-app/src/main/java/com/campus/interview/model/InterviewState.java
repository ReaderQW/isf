package com.campus.interview.model;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 访谈状态机状态，与 Python 版 InterviewState 枚举的字符串值一一对应。
 */
public enum InterviewState {
    GREETING("greeting"),
    ASKING("asking"),
    FOLLOWUP("followup"),
    CONFIRMING("confirming"),
    COMPLETED("completed"),
    FAREWELL("farewell");

    private final String value;

    InterviewState(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }
}
