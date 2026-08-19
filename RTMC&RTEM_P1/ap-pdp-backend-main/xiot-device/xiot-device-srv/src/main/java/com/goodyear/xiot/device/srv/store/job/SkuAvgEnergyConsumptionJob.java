package com.goodyear.xiot.device.srv.store.job;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import com.goodyear.xiot.device.srv.service.SkuAvgEnergyTableService;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.search.ClearScrollRequest;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 独立的定时任务，计算过去30日内每个SKU的锅平均能耗，并将结果存储到数据库。
 * 使用增量更新模式，每天运行一次。
 */
@Slf4j
@Component
public class SkuAvgEnergyConsumptionJob {

    private final RestHighLevelClient esClient;
    private final ObjectMapper objectMapper;
    private final SkuAvgEnergyTableService skuAvgEnergyTableService;

    private static final String SOURCE_ES_INDEX = "device_metrics_electricity_ms_sku";
    private static final int SCROLL_SIZE = 10000;

    @Autowired
    public SkuAvgEnergyConsumptionJob(RestHighLevelClient esClient, ObjectMapper objectMapper, SkuAvgEnergyTableService skuAvgEnergyTableService) {
        this.esClient = esClient;
        this.objectMapper = objectMapper;
        this.skuAvgEnergyTableService = skuAvgEnergyTableService;
    }

    @PostConstruct
    public void runOnStartup() {
        log.info("EsSkuBatchProcessorJob: 应用启动后立即运行一次...");
        this.calculateAndLogAndSaveAvgEnergyConsumption();
    }

    @Scheduled(cron = "0 0 0 * * ?")
    public void calculateAndLogAndSaveAvgEnergyConsumption() {
        log.info("SkuAvgEnergyConsumptionJob: 任务开始，计算过去30日每个SKU的锅平均能耗并入库...");

        ZoneId zoneId = ZoneId.systemDefault();
        LocalDate today = LocalDate.now();
        LocalDate endDate = today.minusDays(1);
        LocalDate startDate = endDate.minusDays(29);

        long startTimestamp = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli();
        long endTimestamp = today.atStartOfDay(zoneId).toInstant().toEpochMilli();

        log.info("计算时间窗口为: [{}, {}]", startDate, endDate);

        try {
            List<SkuProcessedDataDTO> allDocuments = getDocumentsForTimeRange(startTimestamp, endTimestamp);

            if (allDocuments.isEmpty()) {
                log.info("在过去30天内没有找到任何文档。");
                return;
            }

            Map<String, List<SkuProcessedDataDTO>> documentsBySku = allDocuments.stream()
                    .filter(dto -> dto.getSku() != null && dto.getEnergy() != null)
                    .collect(Collectors.groupingBy(SkuProcessedDataDTO::getSku));

            log.info("找到 {} 个SKU需要计算平均能耗。", documentsBySku.size());

            log.info("------------------------- 计算结果 -------------------------");
            List<SkuAvgEnergyTable> entitiesToSave = new ArrayList<>();
            List<SkuAvgEnergyTable> entitiesToUpdate = new ArrayList<>();

            QueryWrapper<SkuAvgEnergyTable> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("start_date", startDate);
            queryWrapper.eq("end_date", endDate);
            List<SkuAvgEnergyTable> existingRecords = skuAvgEnergyTableService.list(queryWrapper);
            Map<String, SkuAvgEnergyTable> existingRecordsMap = existingRecords.stream()
                    .collect(Collectors.toMap(SkuAvgEnergyTable::getSku, record -> record));

            for (Map.Entry<String, List<SkuProcessedDataDTO>> entry : documentsBySku.entrySet()) {
                String sku = entry.getKey();
                List<SkuProcessedDataDTO> skuDocuments = entry.getValue();

                List<String> potNumbers = skuDocuments.stream()
                        .map(SkuProcessedDataDTO::getPotNumber)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());

                Double totalEnergy = skuDocuments.stream()
                        .mapToDouble(SkuProcessedDataDTO::getEnergy)
                        .sum();

                int totalPots = potNumbers.size();
                BigDecimal avgEnergy = (totalPots > 0) ? new BigDecimal(totalEnergy).divide(new BigDecimal(totalPots), 8, RoundingMode.HALF_UP) : BigDecimal.ZERO; //NOSONAR
                if (existingRecordsMap.containsKey(sku)) {
                    SkuAvgEnergyTable entity = existingRecordsMap.get(sku);
                    entity.setEnergy(avgEnergy);
                    entitiesToUpdate.add(entity);
                } else {
                    SkuAvgEnergyTable newEntity = new SkuAvgEnergyTable();
                    newEntity.setSku(sku);
                    newEntity.setEnergy(avgEnergy);
                    newEntity.setStartDate(startDate);
                    newEntity.setEndDate(endDate);
                    entitiesToSave.add(newEntity);
                }
            }

            if (!entitiesToSave.isEmpty()) {
                boolean saved = skuAvgEnergyTableService.saveBatch(entitiesToSave);
                if (saved) {
                    log.info("成功将 {} 条新记录保存到数据库。", entitiesToSave.size());
                } else {
                    log.error("保存新记录到数据库失败。");
                }
            }
            if (!entitiesToUpdate.isEmpty()) {
                boolean updated = skuAvgEnergyTableService.updateBatchById(entitiesToUpdate);
                if (updated) {
                    log.info("成功将 {} 条记录更新到数据库。", entitiesToUpdate.size());
                } else {
                    log.error("更新记录到数据库失败。");
                }
            }

            if (entitiesToSave.isEmpty() && entitiesToUpdate.isEmpty()) {
                log.info("没有需要保存或更新到数据库的记录。");
            }

            log.info("------------------------------------------------------------");

        } catch (Exception e) {
            log.error("SkuAvgEnergyConsumptionJob: 处理过程中发生错误: {}", e.getMessage(), e);
        }
        log.info("SkuAvgEnergyConsumptionJob: 任务完成。");
    }

    private List<SkuProcessedDataDTO> getDocumentsForTimeRange(long startTimestamp, long endTimestamp) throws IOException {
        List<SkuProcessedDataDTO> allDocuments = new ArrayList<>();
        SearchRequest searchRequest = new SearchRequest(SOURCE_ES_INDEX);
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();

        searchSourceBuilder.query(QueryBuilders.rangeQuery("timestamp").gte(startTimestamp).lt(endTimestamp));
        searchSourceBuilder.size(SCROLL_SIZE);
        searchRequest.source(searchSourceBuilder);
        searchRequest.scroll(TimeValue.timeValueMinutes(1L));

        SearchResponse searchResponse = esClient.search(searchRequest, RequestOptions.DEFAULT);
        String scrollId = searchResponse.getScrollId();
        SearchHit[] searchHits = searchResponse.getHits().getHits();

        while (searchHits != null && searchHits.length > 0) {
            for (SearchHit hit : searchHits) {
                SkuProcessedDataDTO dto = objectMapper.readValue(hit.getSourceAsString(), SkuProcessedDataDTO.class);
                allDocuments.add(dto);
            }

            SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
            scrollRequest.scroll(TimeValue.timeValueMinutes(1L));
            searchResponse = esClient.scroll(scrollRequest, RequestOptions.DEFAULT);
            scrollId = searchResponse.getScrollId();
            searchHits = searchResponse.getHits().getHits();
        }

        ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
        clearScrollRequest.addScrollId(scrollId);
        esClient.clearScroll(clearScrollRequest, RequestOptions.DEFAULT);

        return allDocuments;
    }
}