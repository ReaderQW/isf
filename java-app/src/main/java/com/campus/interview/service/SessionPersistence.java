package com.campus.interview.service;

import com.campus.interview.config.AppProperties;
import com.campus.interview.config.StoragePaths;
import com.campus.interview.model.InterviewSession;
import com.campus.interview.model.InterviewState;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 会话持久化（对应 Python 版 session_persistence.py）。
 * 直接读写 data/sessions/*.json，格式与 Python 版完全兼容。
 */
@Service
public class SessionPersistence {

    private static final Logger log = LoggerFactory.getLogger(SessionPersistence.class);
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final String storageDir;
    private final ObjectMapper objectMapper;

    public SessionPersistence(StoragePaths storagePaths, ObjectMapper objectMapper) {
        this.storageDir = storagePaths.sessionsDir();
        this.objectMapper = objectMapper;
        ensureDir();
    }

    public void saveSession(InterviewSession session) {
        File file = new File(storageDir, session.getSessionId() + ".json");
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, session);
        } catch (IOException e) {
            throw new IllegalStateException("保存会话失败: " + file.getPath(), e);
        }
        log.debug("会话已保存: {}", file.getPath());
    }

    public InterviewSession loadSession(String sessionId) {
        File file = new File(storageDir, sessionId + ".json");
        if (!file.exists()) {
            log.debug("会话文件不存在: {}", file.getPath());
            return null;
        }
        try {
            InterviewSession session = objectMapper.readValue(file, InterviewSession.class);
            // 防御性恢复：旧文件可能缺少必要字段
            if (session.getSlotRetryCounts() == null) {
                session.setSlotRetryCounts(new java.util.LinkedHashMap<>());
            }
            if (session.getState() == null) {
                session.setState(InterviewState.GREETING);
            }
            return session;
        } catch (Exception e) {
            log.error("加载会话失败: {}: {}", file.getPath(), e.getMessage());
            return null;
        }
    }

    /** 清理长时间未完成、且未生成报告的会话。返回删除数量。 */
    public int cleanupIncompleteSessions(int maxAgeHours) {
        if (maxAgeHours <= 0) {
            maxAgeHours = 24;
        }
        long thresholdMillis = System.currentTimeMillis() - maxAgeHours * 3600_000L;
        File dir = new File(storageDir);
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null) {
            return 0;
        }
        int deleted = 0;
        for (File file : files) {
            try {
                Map<?, ?> data = objectMapper.readValue(file, Map.class);
                boolean complete = Boolean.TRUE.equals(data.get("is_complete"));
                boolean hasReport = data.get("report_id") != null;
                if (complete || hasReport) {
                    continue;
                }
                long startTs = parseStartTs(data.get("start_time"), file);
                if (startTs < thresholdMillis) {
                    if (Files.deleteIfExists(file.toPath())) {
                        deleted++;
                    }
                }
            } catch (Exception e) {
                // 与 Python 版一致：单个文件异常不中断清理
            }
        }
        return deleted;
    }

    private long parseStartTs(Object startTime, File file) {
        if (startTime instanceof String s && !s.isEmpty()) {
            try {
                return LocalDateTime.parse(s, ISO).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            } catch (Exception ignored) {
                // fall through to file mtime
            }
        }
        return file.lastModified();
    }

    private void ensureDir() {
        Path path = Path.of(storageDir);
        if (!Files.exists(path)) {
            try {
                Files.createDirectories(path);
            } catch (IOException e) {
                throw new IllegalStateException("无法创建会话目录: " + path, e);
            }
        }
    }
}
