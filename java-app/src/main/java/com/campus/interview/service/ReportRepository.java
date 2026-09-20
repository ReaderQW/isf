package com.campus.interview.service;

import com.campus.interview.config.StoragePaths;
import com.campus.interview.model.ReportRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 报告仓库（对应 Python 版 report_repository.py）。
 * 直接读写 data/reports/*.json，格式与 Python 版完全兼容。
 */
@Service
public class ReportRepository {

    private final String storageDir;
    private final ObjectMapper objectMapper;

    public ReportRepository(StoragePaths storagePaths, ObjectMapper objectMapper) {
        this.storageDir = storagePaths.reportsDir();
        this.objectMapper = objectMapper;
        File dir = new File(storageDir);
        if (!dir.exists() && !dir.mkdirs()) {
            // 已存在或创建失败时由具体操作再报错
        }
    }

    public ReportRecord createBaseReport(String scenarioType, String shopName, String sessionId, String contentMarkdown) {
        ReportRecord record = new ReportRecord();
        record.setReportId(newId());
        record.setReportType("base");
        record.setDisplayName("b#" + record.getReportId());
        record.setScenarioType(scenarioType);
        record.setShopName(shopName);
        record.setSessionId(sessionId);
        record.setContentMarkdown(contentMarkdown);
        save(record);
        return record;
    }

    public ReportRecord createSummaryReport(String scenarioType, String shopName, List<String> sourceReportIds, String contentMarkdown) {
        ReportRecord record = new ReportRecord();
        record.setReportId(newId());
        record.setReportType("summary");
        record.setDisplayName("s#" + record.getReportId());
        record.setScenarioType(scenarioType);
        record.setShopName(shopName);
        record.setSourceReportIds(sourceReportIds);
        record.setContentMarkdown(contentMarkdown);
        save(record);
        return record;
    }

    public void save(ReportRecord record) {
        record.setUpdatedAt(LocalDateTime.now());
        File file = new File(storageDir, record.getReportId() + ".json");
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, record);
        } catch (IOException e) {
            throw new IllegalStateException("保存报告失败: " + file.getPath(), e);
        }
    }

    public ReportRecord get(String reportId) {
        File file = new File(storageDir, reportId + ".json");
        if (!file.exists()) {
            return null;
        }
        try {
            return objectMapper.readValue(file, ReportRecord.class);
        } catch (IOException e) {
            return null;
        }
    }

    public List<ReportRecord> listReports() {
        List<ReportRecord> records = new ArrayList<>();
        File dir = new File(storageDir);
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null) {
            return records;
        }
        for (File file : files) {
            try {
                records.add(objectMapper.readValue(file, ReportRecord.class));
            } catch (Exception e) {
                // 与 Python 版一致：跳过损坏文件
            }
        }
        records.sort(Comparator.comparing(ReportRecord::getCreatedAt).reversed());
        return records;
    }

    public boolean rename(String reportId, String newName, int maxLen) {
        ReportRecord record = get(reportId);
        if (record == null) {
            return false;
        }
        String safeName = newName == null ? "" : newName.strip();
        if (safeName.length() > maxLen) {
            safeName = safeName.substring(0, maxLen);
        }
        if (safeName.isEmpty()) {
            return false;
        }
        record.setDisplayName(safeName);
        save(record);
        return true;
    }

    public boolean delete(String reportId) {
        File file = new File(storageDir, reportId + ".json");
        return file.exists() && file.delete();
    }

    public int deleteMany(List<String> reportIds) {
        int count = 0;
        for (String id : reportIds) {
            if (delete(id)) {
                count++;
            }
        }
        return count;
    }

    private String newId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
