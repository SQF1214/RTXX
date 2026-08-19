package com.goodyear.xiot.device.srv.store.job;

import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import com.goodyear.xiot.device.srv.web.es.dto.SkuBatchDetailDTO;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.bulk.BulkProcessor;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.ClearScrollRequest;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.fasterxml.jackson.core.type.TypeReference;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * ES SKU批次数据处理器定时任务。
 * 该任务从Elasticsearch的源索引中读取设备电力度量数据，
 * 进行SKU（产品最小单位）批次维度的聚合、计算，
 * 并将处理后的结果增量写入到目标Elasticsearch索引中。
 * 同时，使用Redis记录上次处理的最新时间戳，实现增量处理。
 * <p>
 * 【优化】
 * - 将不完整的最后一个批次暂时存储到 Redis，并在下次运行时获取并合并，确保数据完整性。
 */
@Slf4j
@Component
public class EsSkuBatchProcessorJob {

    private final RestHighLevelClient esClient;
    private final ObjectMapper objectMapper;
    @Resource
    private ElasticSearchUtil esUtil;
    @Autowired //NOSONAR
    private StringRedisTemplate redisTemplate;

    private static final String SOURCE_ES_INDEX = "device_metrics_electricity_ms";
    private static final String TARGET_ES_INDEX = "device_metrics_electricity_ms_sku";
    private static final int SCROLL_SIZE = 10000;
    private static final int MIN_GROUP_SIZE = 10;
    private static final double MIXER_POWER_THRESHOLD = 200.0;

    private static final String LAST_PROCESSED_TIMESTAMP_KEY = "es_sku_batch_processor:last_timestamp";
    // 新增：用于存储不完整批次的Redis键前缀 //NOSONAR
    private static final String TEMP_BATCH_KEY_PREFIX = "es_sku_batch_processor:temp_batch:";

    @Autowired
    public EsSkuBatchProcessorJob(RestHighLevelClient esClient, ObjectMapper objectMapper, ElasticSearchUtil esUtil) { //NOSONAR
        this.esClient = esClient;
        this.objectMapper = objectMapper;
        this.esUtil = esUtil;
    }

    private static class IdleCalculationResult { //NOSONAR
        Double idleTime;
        Double idlePowerAvg;

        public IdleCalculationResult(Double idleTime, Double idlePowerAvg) {
            this.idleTime = idleTime;
            this.idlePowerAvg = idlePowerAvg;
        }
    }

    @PostConstruct
    public void runOnStartup() {
        System.out.println("EsSkuBatchProcessorJob: 应用启动后立即运行一次...");
        this.processEsSkuBatchData();
    }

    @Scheduled(cron = "0 */5 * * * ?") //NOSONAR
    public void processEsSkuBatchData() {
        System.out.println("EsSkuBatchProcessorJob: 任务开始，处理SKU批次增量数据...");

        BulkProcessor bulkProcessor = null;
        try {
            Long lastProcessedTimestamp = getLastProcessedTimestampFromRedis();
            System.out.println("从 Redis 获取到的上次处理时间戳: " +
                    (lastProcessedTimestamp != null ? new Date(lastProcessedTimestamp) : "无 (首次运行或Redis中无记录)"));

            // 获取上次未处理的临时批次数据
            List<SkuBatchDetailDTO> tempBatchData = getTemporaryBatchFromRedis();
            System.out.println("从 Redis 获取到 " + tempBatchData.size() + " 条临时批次数据。");

            // 获取本次ES新增的文档
            List<SkuBatchDetailDTO> newEsDocuments = getAllDocumentsFromSourceIndex(lastProcessedTimestamp);

            // 合并临时数据和新增数据
            List<SkuBatchDetailDTO> allDocuments = new ArrayList<>(tempBatchData);
            allDocuments.addAll(newEsDocuments);

            if (allDocuments.isEmpty()) {
                System.out.println("源索引和临时缓存中未找到任何新文档。");
                return;
            }

            allDocuments.sort(Comparator.comparing(SkuBatchDetailDTO::getTimestamp));
            List<SkuBatchDetailDTO> filteredDocuments = allDocuments.stream()
                    .filter(dto -> !"0".equals(dto.getBatchNum()) && !"999".equals(dto.getBatchNum())) //NOSONAR
                    .filter(dto -> dto.getMixerPower() != null && dto.getMixerPower() >= 0)
                    .collect(Collectors.toList());

            if (filteredDocuments.isEmpty()) {
                System.out.println("经过锅号过滤后，没有符合条件的文档。");
                updateTimestampAfterProcessing(allDocuments, lastProcessedTimestamp);
                return;
            }

            List<List<SkuBatchDetailDTO>> allSequentialGroups = new ArrayList<>();
            List<SkuBatchDetailDTO> currentGroup = null;

            String prevCompoundName = null;
            String prevBatchNum = null;

            for (SkuBatchDetailDTO dto : filteredDocuments) {
                String currentCompoundName = dto.getCompoundName();
                String currentBatchNum = dto.getBatchNum();

                if (currentGroup == null ||
                        !Objects.equals(currentCompoundName, prevCompoundName) ||
                        !Objects.equals(currentBatchNum, prevBatchNum)) { //NOSONAR

                    if (currentGroup != null && currentGroup.size() >= MIN_GROUP_SIZE) {
                        allSequentialGroups.add(currentGroup);
                    } else if (currentGroup != null && currentGroup.size() < MIN_GROUP_SIZE) {
                        System.out.println("跳过分组（因记录数不足 " + MIN_GROUP_SIZE + "）：" +
                                (prevCompoundName != null ? prevCompoundName : "N/A") + "_" +
                                (prevBatchNum != null ? prevBatchNum : "N/A") + " (" + currentGroup.size() + " 条)。");
                    }

                    currentGroup = new ArrayList<>();
                }

                currentGroup.add(dto);

                prevCompoundName = currentCompoundName;
                prevBatchNum = currentBatchNum;
            }

            if (currentGroup != null && currentGroup.size() >= MIN_GROUP_SIZE) {
                allSequentialGroups.add(currentGroup);
            } else if (currentGroup != null && currentGroup.size() < MIN_GROUP_SIZE) {
                System.out.println("跳过最后一个分组（因记录数不足 " + MIN_GROUP_SIZE + "）：" +
                        (prevCompoundName != null ? prevCompoundName : "N/A") + "_" +
                        (prevBatchNum != null ? prevBatchNum : "N/A") + " (" + currentGroup.size() + " 条)。");
            }

            List<List<SkuBatchDetailDTO>> validGroups = allSequentialGroups.stream()
                    .filter(group -> group.stream().anyMatch(dto ->
                            (dto.getChargeTime() != null && dto.getChargeTime() != 0.0) ||
                                    (dto.getDischargeTime() != null && dto.getDischargeTime() != 0.0)
                    ))
                    .collect(Collectors.toList());

            System.out.println("原始分组数: " + allSequentialGroups.size() + "，筛选后有效分组数: " + validGroups.size());

            if (validGroups.isEmpty()) {
                System.out.println("筛选后没有有效的组，任务结束。");
                updateTimestampAfterProcessing(allDocuments, lastProcessedTimestamp);
                return;
            }

            bulkProcessor = esUtil.createBulkProcessor();

            // *** 核心优化逻辑 START ***
            Long newLastProcessedTimestamp = null;
            int groupsToProcessCount = validGroups.size();

            if (groupsToProcessCount > 1) {
                for (int i = 0; i < groupsToProcessCount - 1; i++) {
                    List<SkuBatchDetailDTO> groupDetails = validGroups.get(i);
                    processAndIndexGroup(bulkProcessor, groupDetails);
                }

                List<SkuBatchDetailDTO> secondToLastGroup = validGroups.get(groupsToProcessCount - 2);
                newLastProcessedTimestamp = getLatestTimestampInGroup(secondToLastGroup);

                List<SkuBatchDetailDTO> lastGroup = validGroups.get(groupsToProcessCount - 1);
                saveTemporaryBatchToRedis(lastGroup);

                System.out.println("已处理 " + (groupsToProcessCount - 1) + " 个完整分组。最后一个分组 (" +
                        lastGroup.get(0).getCompoundName() + "_" +
                        lastGroup.get(0).getBatchNum() + ") 已临时存储到 Redis，将在下一次任务中处理。");

            } else {
                List<SkuBatchDetailDTO> lastGroup = validGroups.get(0);
                saveTemporaryBatchToRedis(lastGroup);
                System.out.println("只找到一个分组，本次任务不处理，已临时存储到 Redis，留待下次。");
            }

            System.out.println("EsSkuBatchProcessorJob: 所有文档已添加到 BulkProcessor。等待批量操作完成...");

            if (newLastProcessedTimestamp != null) {
                updateLastProcessedTimestampInRedis(newLastProcessedTimestamp);
                System.out.println("已更新 Redis 中的最新处理时间戳为: " + new Date(newLastProcessedTimestamp));
            } else {
                System.out.println("本次处理的文档中未找到有效时间戳，不更新Redis时间戳。");
            }
            // *** 核心优化逻辑 END ***

        } catch (Exception e) {
            System.err.println("EsSkuBatchProcessorJob: 处理过程中发生错误: " + e.getMessage());
            log.error(e.toString());
        } finally {
            if (bulkProcessor != null) {
                try {
                    boolean terminated = bulkProcessor.awaitClose(30, TimeUnit.SECONDS);
                    if (terminated) {
                        System.out.println("EsSkuBatchProcessorJob: BulkProcessor 已成功关闭。");
                    } else {
                        System.err.println("EsSkuBatchProcessorJob: BulkProcessor 未在指定时间内关闭。可能存在未发送的数据。");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("EsSkuBatchProcessorJob: 关闭 BulkProcessor 时被中断: " + e.getMessage());
                }
            }
        }
        System.out.println("EsSkuBatchProcessorJob: 数据处理完成。");
    }

    private void processAndIndexGroup(BulkProcessor bulkProcessor, List<SkuBatchDetailDTO> groupDetails) throws IOException {
        String groupIdentifier = groupDetails.get(0).getCompoundName() + "_" + groupDetails.get(0).getBatchNum();
        System.out.println("正在处理分组: [" + groupIdentifier + "]，包含 " + groupDetails.size() + " 条记录。");

        Double maxChargeTimeValue = getMaxChargeTimeInGroup(groupDetails);
        Double maxEnergyInGroup = getMaxEnergyInGroup(groupDetails);
        Double maxDischargeTimeValue = getMaxDischargeTimeInGroup(groupDetails);
        Long latestTimestamp = getLatestTimestampInGroup(groupDetails);

        if (latestTimestamp == null) {
            System.err.println("错误：分组 [" + groupIdentifier + "] 的最新时间戳为 null，跳过此分组处理。");
            return;
        }

        IdleCalculationResult chargeIdleResult = calculateChargeIdle(groupDetails);
        IdleCalculationResult dischargeIdleResult = calculateDischargeIdle(groupDetails);

        SkuProcessedDataDTO outputDocument = new SkuProcessedDataDTO();
        outputDocument.setSku(groupDetails.get(0).getCompoundName());
        outputDocument.setPotNumber(groupDetails.get(0).getBatchNum());
        outputDocument.setChargeTime(maxChargeTimeValue != null ? maxChargeTimeValue : 0.0);
        outputDocument.setDischargeTime(maxDischargeTimeValue != null ? maxDischargeTimeValue : 0.0);
        outputDocument.setChargeIdle(chargeIdleResult.idleTime);
        outputDocument.setChargeIdlePowerAvg(chargeIdleResult.idlePowerAvg);
        outputDocument.setDischargeIdle(dischargeIdleResult.idleTime);
        outputDocument.setDischargeIdlePowerAvg(dischargeIdleResult.idlePowerAvg);
        outputDocument.setTimestamp(latestTimestamp);
        outputDocument.setEnergy(maxEnergyInGroup != null ? maxEnergyInGroup : 0.0);
        outputDocument.setRunNum(groupDetails.get(0).getRunNum());
        IndexRequest request = new IndexRequest(TARGET_ES_INDEX);
        request.id(groupDetails.get(0).getCompoundName() + "_" + groupDetails.get(0).getBatchNum() + "_" + latestTimestamp);
        request.source(objectMapper.writeValueAsString(outputDocument), XContentType.JSON);

        bulkProcessor.add(request);
    }

    private IdleCalculationResult calculateChargeIdle(List<SkuBatchDetailDTO> groupDetails) {
        if (groupDetails == null || groupDetails.isEmpty()) {
            return new IdleCalculationResult(0.0, 0.0);
        }

        int startIndex = -1;
        for (int i = 0; i < groupDetails.size(); i++) {
            if (groupDetails.get(i).getChargeTime() != null && groupDetails.get(i).getChargeTime() != 0.0) {
                startIndex = i;
                break;
            }
        }

        if (startIndex == -1 || groupDetails.get(startIndex).getTimestamp() == null) {
            return new IdleCalculationResult(0.0, 0.0);
        }

        int endIndex = startIndex;
        List<Double> powerValues = new ArrayList<>();

        for (int i = startIndex; i < groupDetails.size(); i++) {
            SkuBatchDetailDTO dto = groupDetails.get(i);
            if (dto.getMixerPower() != null && dto.getMixerPower() < MIXER_POWER_THRESHOLD) {
                endIndex = i;
                powerValues.add(Double.valueOf(dto.getMixerPower()));
            } else {
                break;
            }
        }

        if (powerValues.isEmpty()) {
            return new IdleCalculationResult(0.0, 0.0);
        }

        Long startTimestamp = groupDetails.get(startIndex).getTimestamp();
        Long endTimestamp = groupDetails.get(endIndex).getTimestamp();

        if (startTimestamp == null || endTimestamp == null) {
            return new IdleCalculationResult(0.0, 0.0);
        }

        Double idleTime = (double) Math.max(0, endTimestamp - startTimestamp);
        Double idlePowerAvg = powerValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

        return new IdleCalculationResult(idleTime, idlePowerAvg);
    }

    private IdleCalculationResult calculateDischargeIdle(List<SkuBatchDetailDTO> groupDetails) {
        if (groupDetails == null || groupDetails.isEmpty()) {
            return new IdleCalculationResult(0.0, 0.0);
        }

        int endIndex = groupDetails.size() - 1;
        int startIndex = -1;
        List<Double> powerValues = new ArrayList<>();

        for (int i = endIndex; i >= 0; i--) {
            SkuBatchDetailDTO dto = groupDetails.get(i);
            if (dto.getMixerPower() != null && dto.getMixerPower() < MIXER_POWER_THRESHOLD) {
                startIndex = i;
                powerValues.add(Double.valueOf(dto.getMixerPower()));
            } else {
                break;
            }
        }

        if (startIndex == -1 || groupDetails.get(startIndex).getTimestamp() == null) {
            return new IdleCalculationResult(0.0, 0.0);
        }

        Long startTimestamp = groupDetails.get(startIndex).getTimestamp();
        Long endTimestamp = groupDetails.get(endIndex).getTimestamp();

        if (startTimestamp == null || endTimestamp == null) {
            return new IdleCalculationResult(0.0, 0.0);
        }

        Double idlePowerAvg = powerValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        Double idleTime = (double) Math.max(0, endTimestamp - startTimestamp);

        return new IdleCalculationResult(idleTime, idlePowerAvg);
    }

    private List<SkuBatchDetailDTO> getAllDocumentsFromSourceIndex(Long lastProcessedTimestamp) {
        List<SkuBatchDetailDTO> documents = new ArrayList<>();
        String scrollId = null;

        try {
            SearchRequest searchRequest = new SearchRequest(SOURCE_ES_INDEX);
            SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();

            if (lastProcessedTimestamp != null) {
                searchSourceBuilder.query(QueryBuilders.rangeQuery("timestamp").gt(lastProcessedTimestamp));
            } else {
                searchSourceBuilder.query(QueryBuilders.matchAllQuery());
            }

            searchSourceBuilder.size(SCROLL_SIZE);
            searchRequest.source(searchSourceBuilder);
            searchRequest.scroll(TimeValue.timeValueMinutes(1));

            SearchResponse searchResponse = esClient.search(searchRequest, RequestOptions.DEFAULT); //NOSONAR
            scrollId = searchResponse.getScrollId();
            long totalHits = searchResponse.getHits().getTotalHits().value;
            System.out.println("源索引 [" + SOURCE_ES_INDEX + "] 中符合查询条件（" + (lastProcessedTimestamp != null ? "增量" : "全部") + "）的文档总数: " + totalHits);

            do {
                for (SearchHit hit : searchResponse.getHits().getHits()) {
                    documents.add(objectMapper.readValue(hit.getSourceAsString(), SkuBatchDetailDTO.class));
                }
                System.out.println("已从 ES 获取 " + documents.size() + " 个文档，当前批次获取 " + searchResponse.getHits().getHits().length + " 个文档。");

                if (searchResponse.getHits().getHits().length == 0) {
                    break;
                }

                SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                scrollRequest.scroll(TimeValue.timeValueMinutes(1));

                searchResponse = esClient.scroll(scrollRequest, RequestOptions.DEFAULT); //NOSONAR
                scrollId = searchResponse.getScrollId();
            } while (searchResponse.getHits().getHits().length > 0);

            System.out.println("已完成从源索引 [" + SOURCE_ES_INDEX + "] 获取所有 " + documents.size() + " 个文档。");

        } catch (IOException e) {
            System.err.println("使用 RestHighLevelClient 从 ES 获取文档时发生 IO 错误: " + e.getMessage());
            log.error(e.toString());
        } finally {
            if (scrollId != null) {
                ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
                clearScrollRequest.addScrollId(scrollId);
                try {
                    esClient.clearScroll(clearScrollRequest, RequestOptions.DEFAULT); //NOSONAR
                    System.out.println("成功清除 Scroll 上下文: " + scrollId);
                } catch (IOException e) {
                    System.err.println("清除 Scroll 上下文失败: " + e.getMessage());
                }
            }
        }
        return documents;
    }

    private Long getLastProcessedTimestampFromRedis() {
        String timestampStr = redisTemplate.opsForValue().get(LAST_PROCESSED_TIMESTAMP_KEY);
        if (timestampStr != null && !timestampStr.isEmpty()) {
            try {
                return Long.parseLong(timestampStr);
            } catch (NumberFormatException e) {
                System.err.println("从 Redis 读取的时间戳格式错误: " + timestampStr + ", 错误信息: " + e.getMessage());
                return null;
            }
        }
        return null;
    }

    private void updateLastProcessedTimestampInRedis(Long timestamp) {
        if (timestamp != null) {
            redisTemplate.opsForValue().set(LAST_PROCESSED_TIMESTAMP_KEY, String.valueOf(timestamp));
        }
    }

    private void updateTimestampAfterProcessing(List<SkuBatchDetailDTO> processedDocuments, Long currentRedisTimestamp) { //NOSONAR
        if (processedDocuments == null || processedDocuments.isEmpty()) {
            System.out.println("本次处理的文档列表为空，不更新Redis时间戳。");
            return;
        }

        Long newLatestTimestamp = processedDocuments.stream()
                .map(SkuBatchDetailDTO::getTimestamp)
                .filter(Objects::nonNull)
                .max(Long::compare)
                .orElse(null);

        if (newLatestTimestamp != null) {
            if (currentRedisTimestamp == null || newLatestTimestamp > currentRedisTimestamp) {
                updateLastProcessedTimestampInRedis(newLatestTimestamp);
                System.out.println("已更新 Redis 中的最新处理时间戳为: " + new Date(newLatestTimestamp));
            } else {
                System.out.println("本次处理的最新时间戳 (" + new Date(newLatestTimestamp) +
                        ") 未超过 Redis 中已记录的时间戳 (" + new Date(currentRedisTimestamp) + ")，无需更新。");
            }
        } else {
            System.out.println("本次处理的文档中未找到有效时间戳，不更新Redis时间戳。");
        }
    }

    private Long getLatestTimestampInGroup(List<SkuBatchDetailDTO> groupDetails) {
        return groupDetails.stream()
                .map(SkuBatchDetailDTO::getTimestamp)
                .filter(Objects::nonNull)
                .max(Long::compare)
                .orElse(null);
    }

    private Double getMaxChargeTimeInGroup(List<SkuBatchDetailDTO> groupDetails) {
        return groupDetails.stream()
                .map(SkuBatchDetailDTO::getChargeTime)
                .filter(Objects::nonNull)
                .max(Double::compare)
                .orElse(null);
    }

    private Double getMaxEnergyInGroup(List<SkuBatchDetailDTO> groupDetails) {
        return groupDetails.stream()
                .map(SkuBatchDetailDTO::getBatchEnergy)
                .filter(Objects::nonNull)
                .max(Double::compare)
                .orElse(null);
    }

    private Double getMaxDischargeTimeInGroup(List<SkuBatchDetailDTO> groupDetails) {
        return groupDetails.stream()
                .map(SkuBatchDetailDTO::getDischargeTime)
                .filter(Objects::nonNull)
                .max(Double::compare)
                .orElse(null);
    }

    /**
     * 新增方法：将不完整的批次数据临时存储到 Redis
     *
     * @param batchDetails
     */
    private void saveTemporaryBatchToRedis(List<SkuBatchDetailDTO> batchDetails) {
        if (batchDetails == null || batchDetails.isEmpty()) {
            return;
        }
        String batchIdentifier = getBatchIdentifier(batchDetails);
        if (batchIdentifier == null) {
            System.err.println("无法生成批次标识符，无法存储临时数据。");
            return;
        }
        String key = TEMP_BATCH_KEY_PREFIX + batchIdentifier;
        try {
            String json = objectMapper.writeValueAsString(batchDetails);
            redisTemplate.opsForValue().set(key, json); //NOSONAR
            System.out.println("成功将临时批次数据存储到 Redis，键为: " + key);
        } catch (Exception e) {
            System.err.println("存储临时批次数据到 Redis 失败: " + e.getMessage());
            log.error(e.toString());
        }
    }

    /**
     * 新增方法：从 Redis 获取上次存储的临时批次数据
     *
     * @return
     */
    private List<SkuBatchDetailDTO> getTemporaryBatchFromRedis() {
        List<SkuBatchDetailDTO> allTempData = new ArrayList<>();
        Set<String> keys = redisTemplate.keys(TEMP_BATCH_KEY_PREFIX + "*"); //NOSONAR
        if (keys == null || keys.isEmpty()) {
            return allTempData;
        }

        try {
            for (String key : keys) {
                String json = redisTemplate.opsForValue().get(key); //NOSONAR
                if (json != null) {
                    List<SkuBatchDetailDTO> tempBatch = objectMapper.readValue(json, new TypeReference<List<SkuBatchDetailDTO>>() {
                    });
                    allTempData.addAll(tempBatch);
                    redisTemplate.delete(key);
                    System.out.println("成功从 Redis 获取并移除临时批次数据，键为: " + key);
                }
            }
        } catch (Exception e) {
            System.err.println("从 Redis 获取临时批次数据失败: " + e.getMessage());
            log.error(e.toString());
        }
        return allTempData;
    }

    /**
     * 新增方法：根据分组数据生成一个唯一的批次标识符
     *
     * @param groupDetails
     * @return
     */
    private String getBatchIdentifier(List<SkuBatchDetailDTO> groupDetails) {
        if (groupDetails == null || groupDetails.isEmpty()) {
            return null;
        }
        SkuBatchDetailDTO firstDto = groupDetails.get(0);
        return firstDto.getCompoundName() + "_" + firstDto.getBatchNum();
    }
}