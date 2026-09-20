package com.campus.interview.config;

import com.campus.interview.service.SessionPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 周期清理长时间未完成且无报告的会话（对应 Python 版 app.py 中的 30 分钟节流清理逻辑）。
 */
@Component
public class SessionCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(SessionCleanupTask.class);

    private final SessionPersistence sessionPersistence;
    private final AppProperties props;

    public SessionCleanupTask(SessionPersistence sessionPersistence, AppProperties props) {
        this.sessionPersistence = sessionPersistence;
        this.props = props;
    }

    @Scheduled(fixedDelayString = "#{${app.session-cleanup.interval-minutes:30} * 60 * 1000}")
    public void cleanup() {
        int deleted = sessionPersistence.cleanupIncompleteSessions(props.getSessionCleanup().getMaxAgeHours());
        if (deleted > 0) {
            log.info("已清理 {} 个超时未完成会话", deleted);
        }
    }
}
