package com.campus.interview.config;

import org.springframework.stereotype.Component;

import java.io.File;

/**
 * 存储路径解析：
 * 优先使用当前工作目录下的 config/ 与 data/（与 Python 版一致）；
 * 若当前目录没有而上级目录存在（例如从 java-app/ 目录启动），则回退到上级目录，
 * 从而直接复用 ics 根目录下的场景配置与已有会话/报告数据。
 */
@Component
public class StoragePaths {

    public String configDir() {
        return resolve("config/scenarios");
    }

    public String sessionsDir() {
        return resolve("data/sessions");
    }

    public String reportsDir() {
        return resolve("data/reports");
    }

    private String resolve(String relativePath) {
        File cwdPath = new File(relativePath);
        if (cwdPath.exists()) {
            return relativePath;
        }
        File parentPath = new File("..", relativePath);
        if (parentPath.exists()) {
            return parentPath.getPath();
        }
        // 都不存在：使用当前目录路径（首次运行时创建）
        return relativePath;
    }
}
