package com.campus.interview.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String baseUrl = "http://localhost:8501";
    private final Storage storage = new Storage();
    private final SessionCleanup sessionCleanup = new SessionCleanup();
    private final Llm llm = new Llm();

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public Storage getStorage() {
        return storage;
    }

    public SessionCleanup getSessionCleanup() {
        return sessionCleanup;
    }

    public Llm getLlm() {
        return llm;
    }

    public static class Storage {
        private String sessionsDir = "data/sessions";
        private String reportsDir = "data/reports";

        public String getSessionsDir() {
            return sessionsDir;
        }

        public void setSessionsDir(String sessionsDir) {
            this.sessionsDir = sessionsDir;
        }

        public String getReportsDir() {
            return reportsDir;
        }

        public void setReportsDir(String reportsDir) {
            this.reportsDir = reportsDir;
        }
    }

    public static class SessionCleanup {
        private int maxAgeHours = 24;
        private int intervalMinutes = 30;

        public int getMaxAgeHours() {
            return maxAgeHours;
        }

        public void setMaxAgeHours(int maxAgeHours) {
            this.maxAgeHours = maxAgeHours;
        }

        public int getIntervalMinutes() {
            return intervalMinutes;
        }

        public void setIntervalMinutes(int intervalMinutes) {
            this.intervalMinutes = intervalMinutes;
        }
    }

    public static class Llm {
        private String apiKey = "";
        private String baseUrl = "https://api.siliconflow.cn/v1";
        private String model = "deepseek-ai/DeepSeek-V3";
        private double timeoutSeconds = 30;

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public double getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(double timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }
    }
}
