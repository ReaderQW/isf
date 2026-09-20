package com.campus.interview.web;

import com.campus.interview.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生端访谈的会话级 UI 状态（对应 Python 版 st.session_state 中的访谈字段）。
 * 作用域为 HTTP 会话，与 data/sessions 中的持久化会话通过 sessionId 关联。
 */
public class InterviewChatState {

    private String sessionId;
    private String scenario;
    private String shop;
    private String linkSignature;
    private List<ChatMessage> messages = new ArrayList<>();

    public void reset(String scenario, String shop, String linkSignature) {
        this.sessionId = null;
        this.scenario = scenario;
        this.shop = shop;
        this.linkSignature = linkSignature;
        this.messages = new ArrayList<>();
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getScenario() {
        return scenario;
    }

    public void setScenario(String scenario) {
        this.scenario = scenario;
    }

    public String getShop() {
        return shop;
    }

    public void setShop(String shop) {
        this.shop = shop;
    }

    public String getLinkSignature() {
        return linkSignature;
    }

    public void setLinkSignature(String linkSignature) {
        this.linkSignature = linkSignature;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<ChatMessage> messages) {
        this.messages = messages;
    }
}
