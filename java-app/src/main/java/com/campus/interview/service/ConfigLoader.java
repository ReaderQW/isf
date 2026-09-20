package com.campus.interview.service;

import com.campus.interview.config.StoragePaths;
import com.campus.interview.model.ScenarioConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 场景配置加载器（对应 Python 版 config_loader.py）。
 * 支持按场景缓存基础配置，并将 {shop_name} 占位符替换为具体店铺名。
 */
@Service
public class ConfigLoader {

    private final String configDir;
    private final ObjectMapper objectMapper;
    private final Map<String, ScenarioConfig> cache = new ConcurrentHashMap<>();

    public ConfigLoader(StoragePaths storagePaths, ObjectMapper objectMapper) {
        this.configDir = storagePaths.configDir();
        this.objectMapper = objectMapper;
    }

    /** 加载指定场景的配置，注入店铺名后返回（不缓存注入结果，避免店铺间串扰）。 */
    public ScenarioConfig loadScenario(String scenarioType, String shopName) {
        ScenarioConfig base = loadBase(scenarioType);
        Map<String, Object> raw = objectMapper.convertValue(base, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {
        });
        applyShopName(raw, shopName == null || shopName.isBlank() ? "该商铺" : shopName);
        return objectMapper.convertValue(raw, ScenarioConfig.class);
    }

    /** 获取所有可用的场景类型。 */
    public List<String> getAvailableScenarios() {
        File dir = new File(configDir);
        List<String> result = new ArrayList<>();
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null) {
            return result;
        }
        for (File f : files) {
            result.add(f.getName().replace(".json", ""));
        }
        return result;
    }

    /** 获取场景下可选店铺列表。 */
    public List<String> getShopOptions(String scenarioType) {
        ScenarioConfig config = loadBase(scenarioType);
        return config.getShopOptions() == null ? List.of() : config.getShopOptions();
    }

    private ScenarioConfig loadBase(String scenarioType) {
        return cache.computeIfAbsent(scenarioType, type -> {
            File file = new File(configDir, type + ".json");
            if (!file.exists()) {
                throw new IllegalArgumentException("配置文件不存在: " + file.getPath());
            }
            try {
                return objectMapper.readValue(file, ScenarioConfig.class);
            } catch (Exception e) {
                throw new IllegalStateException("解析场景配置失败: " + file.getPath(), e);
            }
        });
    }

    /** 递归替换字符串中的 {shop_name} 占位符（对应 Python 版 _apply_shop_name）。 */
    @SuppressWarnings("unchecked")
    private void applyShopName(Object data, String shopName) {
        if (data instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : ((Map<Object, Object>) map).entrySet()) {
                Object value = entry.getValue();
                if (value instanceof String s) {
                    ((Map<Object, Object>) map).put(entry.getKey(), s.replace("{shop_name}", shopName));
                } else {
                    applyShopName(value, shopName);
                }
            }
        } else if (data instanceof List<?> list) {
            List<Object> mutable = (List<Object>) list;
            for (int i = 0; i < mutable.size(); i++) {
                Object value = mutable.get(i);
                if (value instanceof String s) {
                    mutable.set(i, s.replace("{shop_name}", shopName));
                } else {
                    applyShopName(value, shopName);
                }
            }
        }
    }
}
