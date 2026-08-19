package com.goodyear.xiot.access; // 请根据您的实际包结构调整

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * PHDataUpdater 类负责与 Redis 交互，管理文件处理的最新时间戳和文件处理状态。
 * 它提供了获取、更新最新时间戳以及批量检查和标记文件处理状态的方法。
 */
@Component
@Slf4j
public class PHDataUpdater {

    // 注入 Spring Data Redis 的 RedisTemplate，用于与 Redis 进行交互
    @Autowired // NOSONAR
    private RedisTemplate<String, String> redisTemplate;

    // Redis 中存储最新时间戳的键前缀
    private static final String LATEST_TIMESTAMP_KEY_PREFIX = "latest_processed_timestamp:";
    // Redis 中存储文件处理状态的键前缀 (如果需要按文件粒度跟踪)
    private static final String FILE_PROCESSED_KEY_PREFIX = "file_processed:";

    /**
     * 从 Redis 获取指定数据类型的最新处理时间戳。
     *
     * @param dataType 数据类型 (例如 "RTEM", "EXT3", "ELCM")
     * @return 最新时间戳字符串，如果不存在则返回 null
     */
    public String getLatestTimestamp(String dataType) {
        String key = LATEST_TIMESTAMP_KEY_PREFIX + dataType;
        try {
            String timestamp = redisTemplate.opsForValue().get(key);
            log.debug("从 Redis 获取 {} 最新时间戳: {}", dataType, timestamp);
            return timestamp;
        } catch (Exception e) {
            log.error("从 Redis 获取 {} 最新时间戳失败: {}", dataType, e.getMessage(), e);
            // 生产环境中，这里可能需要更复杂的错误处理，例如返回一个默认值或抛出特定异常
            return null;
        }
    }

    /**
     * 更新指定数据类型的最新处理时间戳到 Redis。
     *
     * @param dataType 数据类型
     * @param timestamp 最新时间戳字符串
     */
    public void updateLatestTimestamp(String dataType, String timestamp) {
        String key = LATEST_TIMESTAMP_KEY_PREFIX + dataType;
        try {
            redisTemplate.opsForValue().set(key, timestamp);
            log.info("更新 {} 最新时间戳到 Redis: {}", dataType, timestamp);
        } catch (Exception e) {
            log.error("更新 {} 最新时间戳到 Redis 失败: {}", dataType, e.getMessage(), e);
            // 生产环境中，这里可能需要更复杂的错误处理
        }
    }

    /**
     * 批量检查文件是否需要处理。
     * 此方法在当前增量更新逻辑中可能不再直接使用，因为文件过滤已基于时间戳。
     * 但如果您的业务逻辑需要基于其他状态（例如某个文件是否已完全处理成功）进行额外过滤，
     * 则此方法仍然有用。
     *
     * @param filePaths 待检查的文件路径列表（这里应是 S3 Key 或本地临时文件路径）
     * @return 一个Map，键为文件路径，值为Boolean（true表示需要处理，false表示已处理）
     */
    public Map<String, Boolean> shouldProcessFilesBatch(List<String> filePaths) {
        Map<String, Boolean> processStatus = new HashMap<>();
        if (filePaths == null || filePaths.isEmpty()) {
            return processStatus;
        }

        // 构建 Redis 键列表
        List<String> redisKeys = filePaths.stream()
                .map(path -> FILE_PROCESSED_KEY_PREFIX + path)
                .collect(Collectors.toList());

        try {
            // 从 Redis 批量获取文件处理状态
            List<String> statuses = redisTemplate.opsForValue().multiGet(redisKeys);

            for (int i = 0; i < filePaths.size(); i++) {
                String filePath = filePaths.get(i);
                String status = (statuses != null && i < statuses.size()) ? statuses.get(i) : null;
                // 如果 Redis 中没有标记或标记不是 "processed"，则认为需要处理
                processStatus.put(filePath, status == null || !"processed".equals(status));
            }
            log.debug("批量检查文件处理状态完成，共 {} 个文件。", filePaths.size());
        } catch (Exception e) {
            log.error("批量检查文件处理状态失败: {}", e.getMessage(), e);
            // 发生异常时，为了安全起见，可以默认所有文件都需要处理，或者抛出异常
            filePaths.forEach(path -> processStatus.put(path, true));
        }
        return processStatus;
    }

    /**
     * 批量标记文件为已处理。
     *
     * @param processedFiles 已处理的文件路径列表（通常是 S3 Key）
     */
    public void markFilesAsProcessedBatch(List<String> processedFiles) {
        if (processedFiles == null || processedFiles.isEmpty()) {
            return;
        }

        Map<String, String> dataToSet = new HashMap<>();
        for (String filePath : processedFiles) {
            dataToSet.put(FILE_PROCESSED_KEY_PREFIX + filePath, "processed");
        }

        try {
            redisTemplate.opsForValue().multiSet(dataToSet); // 批量设置到 Redis
            log.info("已批量标记 {} 个文件为已处理。", processedFiles.size());
        } catch (Exception e) {
            log.error("批量标记文件为已处理失败: {}", e.getMessage(), e);
            // 生产环境中，这里可能需要更复杂的错误处理，例如记录未成功标记的文件
        }
    }
}
