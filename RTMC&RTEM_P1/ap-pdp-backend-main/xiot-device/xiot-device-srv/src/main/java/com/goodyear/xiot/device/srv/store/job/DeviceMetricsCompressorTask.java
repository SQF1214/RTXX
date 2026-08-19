package com.goodyear.xiot.device.srv.store.job;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.search.ClearScrollRequest;
import org.elasticsearch.action.search.ClearScrollResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.ParsedStringTerms;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 设备指标数据压缩定时任务 - 使用DateTime作为查询条件
 * 每天凌晨2点33分执行，处理60天以前的数据，每分钟每设备只保留首尾两条记录
 */
@Slf4j
@Component
public class DeviceMetricsCompressorTask {

    @Resource
    private ElasticSearchUtil esUtil;

    // 读取需要压缩的索引列表
    private final List<String> compressionIndexes = Arrays.asList(
            "device_metrics",
            "device_metrics_electricity_ms",
            "es-mixer_metric"
    );

    // 自定义索引配置
    private final Map<String, String> indexTimestampFields = new HashMap<>();
    private final Map<String, String> indexDateTimeFields = new HashMap<>();  // DateTime字段配置
    private final Map<String, String> indexDeviceNoFields = new HashMap<>();

    public DeviceMetricsCompressorTask() {
        // 初始化默认的索引字段配置
        indexTimestampFields.put("device_metrics", "timestamp");
        indexDateTimeFields.put("device_metrics", "DateTime");  // DateTime字段
        indexDeviceNoFields.put("device_metrics", "deviceNo");

        indexTimestampFields.put("device_metrics_electricity_ms", "timestamp");
        indexDateTimeFields.put("device_metrics_electricity_ms", "DateTime");
        indexDeviceNoFields.put("device_metrics_electricity_ms", "deviceNo");

        indexTimestampFields.put("es-mixer_metric", "timestamp");
        indexDateTimeFields.put("es-mixer_metric", "DateTime");
        indexDeviceNoFields.put("es-mixer_metric", "deviceNo");
    }

//    @PostConstruct
//    public void runOnStartup() {
//        log.info("应用启动后立即运行一次数据压缩任务...");
//        this.compressDeviceMetricsByMinute();
//    }

    /**
     * 定时任务：每天凌晨1点整执行
     * cron表达式: 0 0 1 * * ? 表示每天凌晨1点整执行
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void compressDeviceMetricsByMinute() {
        log.info("开始执行设备指标数据压缩任务，处理索引: {}，仅处理60天以前的数据", compressionIndexes);

        // 计算60天前的UTC时间
        String sixtyDaysAgoDateTime = calculateSixtyDaysAgoUTCDateTime();

        for (String index : compressionIndexes) {
            try {
                String timestampField = getTimestampField(index);
                String dateTimeField = getDateTimeField(index);  // 获取DateTime字段
                String deviceNoField = getDeviceNoField(index);
                log.info("开始压缩索引 {} 的数据，时间戳字段: {}，DateTime字段: {}，设备编号字段: {}",
                        index, timestampField, dateTimeField, deviceNoField);
                log.info("DateTime截止时间: {}", sixtyDaysAgoDateTime);

                // 检查索引中是否有符合条件的数据
                long dataCount = checkDataCount(index, dateTimeField, sixtyDaysAgoDateTime);
                log.info("索引 {} 在60天前的数据量: {}", index, dataCount);

                if (dataCount == 0) {
                    log.info("索引 {} 没有符合条件的数据，跳过", index);
                    continue;
                }

                // 直接批量处理索引数据
                processIndexDataDirectly(index, timestampField, dateTimeField, deviceNoField, sixtyDaysAgoDateTime);

                log.info("索引 {} 数据压缩完成", index);
            } catch (Exception e) {
                log.error("索引 {} 数据压缩失败", index, e);
            }
        }

        log.info("设备指标数据压缩任务执行完成");
    }

    /**
     * 直接批量处理索引数据（修复版）
     */
    private void processIndexDataDirectly(String index, String timestampField, String dateTimeField, String deviceNoField, String cutoffDateTime) throws Exception {
        log.info("开始直接处理索引 {} 的数据", index);

        // 动态调整参数
        int batchSize = determineOptimalBatchSize(index);
        int scrollMinutes = 60;

        log.info("使用参数 - 查询批次: {}, 滚动时间: {}分钟", batchSize, scrollMinutes);

        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        searchSourceBuilder.query(
                QueryBuilders.rangeQuery(dateTimeField).lt(cutoffDateTime)
        );
        searchSourceBuilder.sort(timestampField, SortOrder.ASC);
        searchSourceBuilder.size(batchSize);

        SearchRequest searchRequest = new SearchRequest(index);
        searchRequest.source(searchSourceBuilder);
        searchRequest.scroll(TimeValue.timeValueMinutes(scrollMinutes));

        SearchResponse response = esUtil.getHighClient().search(searchRequest, RequestOptions.DEFAULT);
        String scrollId = response.getScrollId();

        long totalProcessed = 0;
        long totalDeleted = 0;
        long batchCount = 0;
        long startTime = System.currentTimeMillis();

        try {
            do {
                SearchHit[] hits = response.getHits().getHits();

                if (hits.length == 0) {
                    break;
                }

                batchCount++;

                // 每10个批次记录一次进度
                if (batchCount % 10 == 1) {
                    long elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000;
                    log.info("处理进度 - 批次: {}, 已处理: {} 条, 已删除: {} 条, 耗时: {} 秒",
                            batchCount, totalProcessed, totalDeleted, elapsedSeconds);
                }

                // 批量处理这一批数据
                int deletedInBatch = processBatchData(hits, timestampField, deviceNoField);
                totalDeleted += deletedInBatch;
                totalProcessed += hits.length;

                // 获取下一批数据
                if (response.getScrollId() != null) {
                    org.elasticsearch.action.search.SearchScrollRequest scrollRequest =
                            new org.elasticsearch.action.search.SearchScrollRequest(response.getScrollId());
                    scrollRequest.scroll(TimeValue.timeValueMinutes(scrollMinutes));
                    response = esUtil.getHighClient().scroll(scrollRequest, RequestOptions.DEFAULT);
                }

                // 智能休眠：根据处理速度调整
                if (batchCount % 20 == 0) {
                    smartSleep(totalProcessed, startTime);
                }

            } while (response.getHits().getHits().length > 0 && response.getScrollId() != null);

        } finally {
            if (scrollId != null) {
                clearScroll(scrollId);
            }
        }

        long totalTime = (System.currentTimeMillis() - startTime) / 1000;
        log.info("索引 {} 处理完成 - 总处理: {} 条, 删除: {} 条, 批次: {} 个, 耗时: {} 秒",
                index, totalProcessed, totalDeleted, batchCount, totalTime);
    }

    /**
     * 动态确定最优批次大小
     */
    private int determineOptimalBatchSize(String index) {
        try {
            // **大幅提升批次大小**
            if (index.contains("electricity")) { //NOSONAR
                return 10000;  // 电力数据量大  //NOSONAR
            } else if (index.contains("mixer")) { //NOSONAR
                return 10000;   // 混合器数据量中等 //NOSONAR
            } else {
                return 10000; // 其他索引用最大批次 //NOSONAR
            }
        } catch (Exception e) {
            return 10000;  // 默认使用较大批次 //NOSONAR
        }
    }
    /**
     * **高性能批量删除所有记录**
     */
    private int bulkDeleteAllRecords(List<SearchHit> allRecordsToDelete) throws Exception {
        log.debug("准备批量删除 {} 条记录", allRecordsToDelete.size());

        int totalDeleted = 0;
        final int BULK_SIZE = 1000; // **大幅提升批次大小**

        // **性能优化：减少日志输出**
        int logCounter = 0;

        // 分批执行删除操作
        for (int i = 0; i < allRecordsToDelete.size(); i += BULK_SIZE) {
            int endIndex = Math.min(i + BULK_SIZE, allRecordsToDelete.size());
            List<SearchHit> batchToDelete = allRecordsToDelete.subList(i, endIndex);

            BulkRequest bulkRequest = new BulkRequest();

            for (SearchHit hit : batchToDelete) {
                bulkRequest.add(new DeleteRequest(hit.getIndex(), hit.getId()));
            }

            if (bulkRequest.numberOfActions() > 0) {
                // **减少日志频率**
                logCounter++;
                if (logCounter % 10 == 0) {  // 每10个批次记录一次
                    log.debug("执行批量删除批次 {}, 操作数: {}", logCounter, bulkRequest.numberOfActions());
                }

                BulkResponse bulkResponse = esUtil.getHighClient().bulk(bulkRequest, RequestOptions.DEFAULT);
                if (bulkResponse.hasFailures()) {
                    log.error("批量删除失败，批次: {}, 操作数: {}", logCounter, bulkRequest.numberOfActions());
                    continue;
                }
                totalDeleted += bulkRequest.numberOfActions();
            }
        }

        log.info("批量删除完成，总共删除了 {} 条记录", totalDeleted);
        return totalDeleted;
    }
    /**
     * **优化后的智能休眠**
     */
    private void smartSleep(long totalProcessed, long startTime) throws InterruptedException {
        long elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000;

        // **优化：只有在极高吞吐量时才休眠**
        if (elapsedSeconds > 0 && totalProcessed / elapsedSeconds > 50000) {  // 提高阈值到50000
            long sleepTime = Math.min(100, totalProcessed / 200000); // 减少休眠时间
            if (sleepTime > 5) {  // 降低最小休眠时间
                Thread.sleep(sleepTime);
            }
        }
    }

    /**
     * 处理一批数据（**高性能优化版**）
     */
    private int processBatchData(SearchHit[] hits, String timestampField, String deviceNoField) throws Exception {
        log.debug("开始处理批次数据，共 {} 条记录", hits.length);

        // 正确的分组方式：按设备+分钟分组
        Map<String, List<SearchHit>> deviceMinuteGroups = new HashMap<>();

        for (SearchHit hit : hits) {
            Map<String, Object> source = hit.getSourceAsMap();
            Object timestampObj = source.get(timestampField);
            Object deviceNoObj = source.get(deviceNoField);

            if (timestampObj instanceof Long) {
                Long timestamp = (Long) timestampObj;
                String deviceNo = deviceNoObj != null ? deviceNoObj.toString() : "unknown";

                // 关键：正确的分组键 = 设备号_分钟时间
                String minuteKey = getMinuteKey(timestamp);
                String groupKey = deviceNo + "_" + minuteKey;  // 设备_分钟

                deviceMinuteGroups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(hit);
            }
        }

        log.debug("创建了 {} 个设备分钟分组", deviceMinuteGroups.size());

        int totalDeleted = 0;

        // **性能优化：批量处理所有分组**
        List<SearchHit> allRecordsToDelete = new ArrayList<>();

        // 正确处理每个分组
        for (Map.Entry<String, List<SearchHit>> entry : deviceMinuteGroups.entrySet()) {
            List<SearchHit> groupHits = entry.getValue();

            if (groupHits.size() <= 2) {
                continue; // 无需压缩
            }

            // 按时间戳排序
            sortHitsByTimestamp(groupHits, timestampField);

            // 正确保留首尾记录
            Set<String> idsToKeep = new HashSet<>();
            String firstId = groupHits.get(0).getId();
            String lastId = groupHits.get(groupHits.size() - 1).getId();

            idsToKeep.add(firstId);
            if (!firstId.equals(lastId)) {
                idsToKeep.add(lastId);
            }

            // 收集需要删除的记录
            for (SearchHit hit : groupHits) {
                if (!idsToKeep.contains(hit.getId())) {
                    allRecordsToDelete.add(hit);
                }
            }
        }

        // **一次性批量删除所有记录**
        if (!allRecordsToDelete.isEmpty()) {
            totalDeleted = bulkDeleteAllRecords(allRecordsToDelete);
        }

        log.debug("批次处理完成，总共删除了 {} 条记录", totalDeleted);
        return totalDeleted;
    }
    /**
     * **修复后的删除方法 - 正确保留指定ID**
     */
    private int deleteRecordsExcept(List<SearchHit> allHits, Set<String> idsToKeep) throws Exception {
        // 计算需要删除的记录
        List<SearchHit> recordsToDelete = new ArrayList<>();
        for (SearchHit hit : allHits) {
            if (!idsToKeep.contains(hit.getId())) {
                recordsToDelete.add(hit);
            }
        }

        if (recordsToDelete.isEmpty()) {
            return 0;
        }

        // **安全检查：删除比例过高**
        double deleteRatio = (double) recordsToDelete.size() / allHits.size();
        if (deleteRatio > 0.9) {
            log.warn("警告：删除比例过高: {:.2f}%，可能存在错误", deleteRatio * 100);
            return 0;
        }

        int totalDeleted = 0;
        final int BULK_SIZE = 5000;

        // 分批执行删除操作
        for (int i = 0; i < recordsToDelete.size(); i += BULK_SIZE) {
            int endIndex = Math.min(i + BULK_SIZE, recordsToDelete.size());
            List<SearchHit> batchToDelete = recordsToDelete.subList(i, endIndex);

            BulkRequest bulkRequest = new BulkRequest();

            for (SearchHit hit : batchToDelete) {
                bulkRequest.add(new DeleteRequest(hit.getIndex(), hit.getId()));
            }

            if (bulkRequest.numberOfActions() > 0) {
                BulkResponse bulkResponse = esUtil.getHighClient().bulk(bulkRequest, RequestOptions.DEFAULT);
                if (bulkResponse.hasFailures()) {
                    log.error("索引 {} 批量删除失败", batchToDelete.get(0).getIndex());
                    continue;
                }
                totalDeleted += bulkRequest.numberOfActions();
            }
        }

        return totalDeleted;
    }

    /**
     * 检查符合条件的数据量
     */
    private long checkDataCount(String index, String dateTimeField, String cutoffDateTime) {
        try {
            SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
            searchSourceBuilder.query(
                    QueryBuilders.rangeQuery(dateTimeField)
                            .lt(cutoffDateTime)  // 小于截止时间
            );
            searchSourceBuilder.size(0); // 不返回具体文档，只获取总数

            SearchRequest searchRequest = new SearchRequest(index);
            searchRequest.source(searchSourceBuilder);

            SearchResponse response = esUtil.getHighClient().search(searchRequest, RequestOptions.DEFAULT);
            return response.getHits().getTotalHits().value;
        } catch (Exception e) {
            log.error("检查数据量失败", e);
            return 0;
        }
    }

    /**
     * 按时间戳排序SearchHit列表
     */
    private void sortHitsByTimestamp(List<SearchHit> hits, String timestampField) {
        hits.sort((hit1, hit2) -> {
            Object ts1Obj = hit1.getSourceAsMap().get(timestampField);
            Object ts2Obj = hit2.getSourceAsMap().get(timestampField);

            Long ts1 = null, ts2 = null;

            if (ts1Obj instanceof Long) {
                ts1 = (Long) ts1Obj;
            } else if (ts1Obj instanceof String) {
                try {
                    ts1 = Long.parseLong((String) ts1Obj);
                } catch (NumberFormatException e) {
                    return 0;
                }
            }

            if (ts2Obj instanceof Long) {
                ts2 = (Long) ts2Obj;
            } else if (ts2Obj instanceof String) {
                try {
                    ts2 = Long.parseLong((String) ts2Obj);
                } catch (NumberFormatException e) {
                    return 0;
                }
            }

            if (ts1 == null || ts2 == null) {
                return 0;
            }

            return Long.compare(ts1, ts2);
        });
    }

    /**
     * 将时间戳转换为分钟级别的时间字符串 (格式: yyyy-MM-dd HH:mm)
     * 使用UTC时区处理
     */
    private String getMinuteKey(Long timestamp) {
        LocalDateTime dateTime = Instant.ofEpochMilli(timestamp)
                .atZone(ZoneId.of("UTC"))  // 明确使用UTC时区
                .toLocalDateTime();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return dateTime.format(formatter);
    }

    /**
     * 获取索引对应的时间戳字段
     */
    private String getTimestampField(String index) {
        return indexTimestampFields.getOrDefault(index, "timestamp");
    }

    /**
     * 获取索引对应的DateTime字段
     */
    private String getDateTimeField(String index) {
        return indexDateTimeFields.getOrDefault(index, "DateTime");
    }

    /**
     * 获取索引对应的设备编号字段
     */
    private String getDeviceNoField(String index) {
        return indexDeviceNoFields.getOrDefault(index, "deviceNo");
    }

    /**
     * 计算60天前的UTC DateTime
     */
    private String calculateSixtyDaysAgoUTCDateTime() {
        LocalDateTime sixtyDaysAgoDateTime = LocalDateTime.now(ZoneId.of("UTC")).minusDays(180)
                .withHour(23)
                .withMinute(59)
                .withSecond(59)
                .withNano(999_999_999);

        // 转换为UTC时区的ISO格式 (Z结尾表示UTC)
        return sixtyDaysAgoDateTime.atOffset(ZoneOffset.UTC).format(DateTimeFormatter.ISO_INSTANT);
    }

    /**
     * 清理scroll
     */
    private void clearScroll(String scrollId) {
        try {
            ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
            clearScrollRequest.addScrollId(scrollId);
            ClearScrollResponse clearScrollResponse = esUtil.getHighClient().clearScroll(clearScrollRequest, RequestOptions.DEFAULT);
            if (!clearScrollResponse.isSucceeded()) {
                log.warn("ES 游标清除失败");
            }
        } catch (Exception e) {
            log.warn("清理scroll时发生错误", e);
        }
    }
}