package com.goodyear.xiot.device.srv.web.es;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.store.job.SkuProcessedDataDTO;
import com.goodyear.xiot.device.srv.web.es.dto.ElectricityDataDTO;
import com.goodyear.xiot.device.srv.web.es.dto.ElectricityQueryDTO;
import com.goodyear.xiot.device.srv.web.es.dto.SkuQueryDTO;
import org.elasticsearch.action.search.ClearScrollRequest;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/batch-num-energy-analysis")
public class BatchNumEnergyController {

    private final RestHighLevelClient esClient;
    private final ObjectMapper objectMapper;
    private static final String ES_INDEX_SKU_PROCESSED = "device_metrics_electricity_ms_sku";
    private static final String ES_INDEX_ELECTRICITY = "device_metrics_electricity";

    @Autowired
    public BatchNumEnergyController(RestHighLevelClient esClient, ObjectMapper objectMapper) {
        this.esClient = esClient;
        this.objectMapper = objectMapper;
    }

    /**
     * 根据时间维度（年/月/周/日/时）计算能耗除以锅数的值。
     * 该方法会分别查询锅数和能耗两个索引，然后进行合并计算。
     *
     * @param queryDTO 包含时间范围 (startTime, endTime), SKU (compoundName) 和时间维度类型 (type) 的查询条件。
     * @return 包含聚合指标和能耗/锅数数据的响应对象。
     * @throws IOException 如果ES查询过程中发生IO错误。
     */
    @PostMapping("/energy-per-batch")
    public R<Map<String, Object>> getEnergyPerBatchByTime(@RequestBody ElectricityQueryDTO queryDTO) throws IOException {
        String aggregationType = queryDTO.getType().toLowerCase();

        // 验证聚合类型
        if (!Arrays.asList("month", "week", "day", "hour").contains(aggregationType)) {
            return new R<>(R.FAIL, "无效的聚合类型 (type)。支持的值为:  month, week, day, hour。", null);
        }

        // 1. 查询并聚合锅数数据
        Map<String, Long> batchCountMap = getAggregatedCounts(ES_INDEX_SKU_PROCESSED, queryDTO);

        // 2. 查询并聚合能耗数据
        Map<String, Double> energySumMap = getAggregatedSums(ES_INDEX_ELECTRICITY, queryDTO, queryDTO.getMetric());

        // 3. 合并数据并计算每锅能耗
        List<Map<String, Object>> aggregatedResultsList = new ArrayList<>();
        Set<String> allTimeUnits = new HashSet<>();
        allTimeUnits.addAll(batchCountMap.keySet());
        allTimeUnits.addAll(energySumMap.keySet());

        List<String> sortedTimeUnits = new ArrayList<>(allTimeUnits);
        Collections.sort(sortedTimeUnits);

        for (String timeUnit : sortedTimeUnits) {
            double totalEnergy = energySumMap.getOrDefault(timeUnit, 0.0);
            long batchCount = batchCountMap.getOrDefault(timeUnit, 0L);
            double energyPerBatch = 0.0;
            if (batchCount > 0) {
                if (aggregationType.equals("day")) {
                    if (batchCount<100) {
                        energyPerBatch = 0.0;
                    }else {
                        energyPerBatch = totalEnergy / batchCount;
                    }
                }else {
                    energyPerBatch = totalEnergy / batchCount;
                }
            }

            Map<String, Object> dataEntry = new HashMap<>();
            dataEntry.put("time", timeUnit);
            dataEntry.put("totalEnergy", totalEnergy);
            dataEntry.put("batchCount", batchCount);
            dataEntry.put("energyPerBatch", energyPerBatch);
            aggregatedResultsList.add(dataEntry);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("chartData", aggregatedResultsList);
        return new R<>(R.SUCCESS, "查询成功", result);
    }

    /**
     * 新增接口：根据时间维度计算固定的两个metric的总能耗并除以锅数。
     *
     * @param queryDTO 包含时间范围 (startTime, endTime) 和时间维度类型 (type) 的查询条件。
     * @return 包含聚合能耗数据的响应对象。
     * @throws IOException 如果ES查询过程中发生IO错误。
     */
    @PostMapping("/electricity")
    public R<Map<String, Object>> getCombinedElectricityMetrics(@RequestBody ElectricityQueryDTO queryDTO) throws IOException {
        String aggregationType = queryDTO.getType().toLowerCase();
        // 验证聚合类型
        if (!Arrays.asList("month", "week", "day", "hour", "15min").contains(aggregationType)) {
            return new R<>(R.FAIL, "无效的聚合类型 (type)。支持的值为:  month, week, day, hour,15min。", null);
        }

        // 定义要查询的固定 metric
        String metric1 = "P-M-4-Electricity-TR402-KWH";
        String metric2 = "P-M-4-Electricity-TR401-KWH";

        // 1. 分别查询并聚合两个 metric 的能耗数据
        Map<String, Double> energySumMap1 = getAggregatedSums(ES_INDEX_ELECTRICITY, queryDTO, metric1);
        Map<String, Double> energySumMap2 = getAggregatedSums(ES_INDEX_ELECTRICITY, queryDTO, metric2);
        if (aggregationType.equals("15min")) {
            // 3. 合并数据并计算每锅能耗
            List<Map<String, Object>> aggregatedResultsList = new ArrayList<>();
            Set<String> allTimeUnits = new HashSet<>();
            allTimeUnits.addAll(energySumMap1.keySet());
            allTimeUnits.addAll(energySumMap2.keySet());
            List<String> sortedTimeUnits = new ArrayList<>(allTimeUnits);
            Collections.sort(sortedTimeUnits);
            for (String timeUnit : sortedTimeUnits) {
                double totalEnergy401 = energySumMap2.getOrDefault(timeUnit, 0.0);
                double totalEnergy402 = energySumMap1.getOrDefault(timeUnit, 0.0);
                double totalEnergy = energySumMap1.getOrDefault(timeUnit, 0.0) + energySumMap2.getOrDefault(timeUnit, 0.0);
                Map<String, Object> dataEntry = new HashMap<>();
                dataEntry.put("time", timeUnit);
                dataEntry.put("totalEnergy", totalEnergy);
                dataEntry.put("totalEnergy401", totalEnergy401);
                dataEntry.put("totalEnergy402", totalEnergy402);
                aggregatedResultsList.add(dataEntry);
            }
            Map<String, Object> result = new HashMap<>();
            result.put("chartData", aggregatedResultsList);
            return new R<>(R.SUCCESS, "查询成功", result);
        }
        // 2. 查询并聚合锅数数据
        Map<String, Long> batchCountMap = getAggregatedCounts(ES_INDEX_SKU_PROCESSED, queryDTO);

        // 3. 合并数据并计算每锅能耗
        List<Map<String, Object>> aggregatedResultsList = new ArrayList<>();
        Set<String> allTimeUnits = new HashSet<>();
        allTimeUnits.addAll(energySumMap1.keySet());
        allTimeUnits.addAll(energySumMap2.keySet());
        allTimeUnits.addAll(batchCountMap.keySet());

        List<String> sortedTimeUnits = new ArrayList<>(allTimeUnits);
        Collections.sort(sortedTimeUnits);

        for (String timeUnit : sortedTimeUnits) {
            double totalEnergy401 = energySumMap2.getOrDefault(timeUnit, 0.0);
            double totalEnergy402 = energySumMap1.getOrDefault(timeUnit, 0.0);
            double totalEnergy = energySumMap1.getOrDefault(timeUnit, 0.0) + energySumMap2.getOrDefault(timeUnit, 0.0);
            long batchCount = batchCountMap.getOrDefault(timeUnit, 0L);
            double energyPerBatch = 0.0;
            if (batchCount > 0) {
                if (aggregationType.equals("day")) {
                    if (batchCount<100) {
                        energyPerBatch = 0.0;
                    }else {
                        energyPerBatch = totalEnergy / batchCount;
                    }
                }else {
                    energyPerBatch = totalEnergy / batchCount;
                }
            }

            Map<String, Object> dataEntry = new HashMap<>();
            dataEntry.put("time", timeUnit);
            dataEntry.put("totalEnergy", totalEnergy);
            dataEntry.put("totalEnergy401", totalEnergy401);
            dataEntry.put("totalEnergy402", totalEnergy402);
            dataEntry.put("batchCount", batchCount);
            dataEntry.put("energyPerBatch", energyPerBatch);
            aggregatedResultsList.add(dataEntry);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("chartData", aggregatedResultsList);
        return new R<>(R.SUCCESS, "查询成功", result);
    }

    @PostMapping("/ca")
    public R<Map<String, Object>> getCombinedCAetrics(@RequestBody ElectricityQueryDTO queryDTO) throws IOException {
        String aggregationType = queryDTO.getType().toLowerCase();
        // 验证聚合类型
        if (!Arrays.asList("month", "week", "day", "hour", "15min").contains(aggregationType)) {
            return new R<>(R.FAIL, "无效的聚合类型 (type)。支持的值为:  month, week, day, hour,15min。", null);
        }

        // 定义要查询的固定 metric
        String metric1 = "P-M-4-CA-RAM";
        String metric2 = "P-M-4-CA-Other";

        // 1. 分别查询并聚合两个 metric 的能耗数据
        Map<String, Double> energySumMap1 = getAggregatedSums(ES_INDEX_ELECTRICITY, queryDTO, metric1);
        Map<String, Double> energySumMap2 = getAggregatedSums(ES_INDEX_ELECTRICITY, queryDTO, metric2);
        if (aggregationType.equals("15min")) {
            // 3. 合并数据并计算每锅能耗
            List<Map<String, Object>> aggregatedResultsList = new ArrayList<>();
            Set<String> allTimeUnits = new HashSet<>();
            allTimeUnits.addAll(energySumMap1.keySet());
            allTimeUnits.addAll(energySumMap2.keySet());
            List<String> sortedTimeUnits = new ArrayList<>(allTimeUnits);
            Collections.sort(sortedTimeUnits);
            for (String timeUnit : sortedTimeUnits) {
                double totalCA = energySumMap1.getOrDefault(timeUnit, 0.0);
                double totalOther = energySumMap2.getOrDefault(timeUnit, 0.0);
                double totalEnergy = energySumMap1.getOrDefault(timeUnit, 0.0) + energySumMap2.getOrDefault(timeUnit, 0.0);
                Map<String, Object> dataEntry = new HashMap<>();
                dataEntry.put("time", timeUnit);
                dataEntry.put("totalEnergy", totalEnergy);
                dataEntry.put("totalCA", totalCA);
                dataEntry.put("totalOther", totalOther);
                aggregatedResultsList.add(dataEntry);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("chartData", aggregatedResultsList);
            return new R<>(R.SUCCESS, "查询成功", result);
        }
        // 2. 查询并聚合锅数数据
        Map<String, Long> batchCountMap = getAggregatedCounts(ES_INDEX_SKU_PROCESSED, queryDTO);
        // 3. 合并数据并计算每锅能耗
        List<Map<String, Object>> aggregatedResultsList = new ArrayList<>();
        Set<String> allTimeUnits = new HashSet<>();
        allTimeUnits.addAll(energySumMap1.keySet());
        allTimeUnits.addAll(energySumMap2.keySet());
        allTimeUnits.addAll(batchCountMap.keySet());

        List<String> sortedTimeUnits = new ArrayList<>(allTimeUnits);
        Collections.sort(sortedTimeUnits);

        for (String timeUnit : sortedTimeUnits) {
            double totalCA = energySumMap1.getOrDefault(timeUnit, 0.0);
            double totalOther = energySumMap2.getOrDefault(timeUnit, 0.0);
            double totalEnergy = energySumMap1.getOrDefault(timeUnit, 0.0) + energySumMap2.getOrDefault(timeUnit, 0.0);
            long batchCount = batchCountMap.getOrDefault(timeUnit, 0L);
            double energyPerBatch = 0.0;
            if (batchCount > 0) {
                if (aggregationType.equals("day")) {
                    if (batchCount<100) {
                        energyPerBatch = 0.0;
                    }else {
                        energyPerBatch = totalEnergy / batchCount;
                    }
                }else {
                    energyPerBatch = totalEnergy / batchCount;
                }
            }
            Map<String, Object> dataEntry = new HashMap<>();
            dataEntry.put("time", timeUnit);
            dataEntry.put("totalEnergy", totalEnergy);
            dataEntry.put("totalCA", totalCA);
            dataEntry.put("totalOther", totalOther);
            dataEntry.put("batchCount", batchCount);
            dataEntry.put("energyPerBatch", energyPerBatch);
            aggregatedResultsList.add(dataEntry);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("chartData", aggregatedResultsList);
        return new R<>(R.SUCCESS, "查询成功", result);
    }

    /**
     * 通用的聚合求和方法，用于从 ES 索引中查询数据并按时间维度计算能耗差值。
     *
     * @param index    ES 索引名称
     * @param queryDTO 查询条件
     * @param metric   可选的 metric 过滤条件
     * @return 聚合后的数据差值 Map
     * @throws IOException
     */
    private Map<String, Double> getAggregatedSums(String index, ElectricityQueryDTO queryDTO, String metric) throws IOException {
        SearchRequest searchRequest = buildSearchRequest(index, queryDTO, metric);
        List<ElectricityDataDTO> dataList = parseData(searchRequest, ElectricityDataDTO.class);
        if (queryDTO.getType().equals("15min")) {
            Map<String, Double> energySumMap = new HashMap<>();
            dataList.sort(Comparator.comparing(ElectricityDataDTO::getTimestamp));
            for (int i = 1; i < dataList.size(); i++) {
                ElectricityDataDTO prevData = dataList.get(i - 1);
                ElectricityDataDTO currData = dataList.get(i);
                // 如果当前读数小于或等于前一个读数，跳过
//                if (currData.getValue().compareTo(prevData.getValue()) <= 0) {
//                    continue;
//                }

                long timeDifference = currData.getTimestamp() - prevData.getTimestamp();

                // 如果时间差大于0，则进行处理
                if (timeDifference > 0) {
                    BigDecimal diff;
                    // 增加的判断逻辑：如果时间差大于30分钟，则认为期间没有有效数据，差值为0
                    if (timeDifference > 30 * 60 * 1000) {
                        diff = BigDecimal.ZERO;
                    } else if (prevData.getValue().compareTo(BigDecimal.ZERO) == 0) {
                        diff = BigDecimal.ZERO;
                    } else if (currData.getValue().compareTo(BigDecimal.ZERO) == 0) {
                        diff = BigDecimal.ZERO;
                    } else {
                        diff = currData.getValue().subtract(prevData.getValue());
                        diff = (diff.compareTo(BigDecimal.ZERO) < 0) ? BigDecimal.ZERO : diff;
                    }
                    String timeKey = LocalDateTime.ofInstant(Instant.ofEpochMilli(currData.getTimestamp()), ZoneId.of("Asia/Shanghai"))
                            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    energySumMap.put(timeKey, diff.doubleValue());
                }
            }
            return energySumMap;
        } else {
            Map<String, Double> energySumMap = new HashMap<>();
            Map<String, List<ElectricityDataDTO>> groupedData = dataList.stream()
                    .sorted(Comparator.comparing(ElectricityDataDTO::getTimestamp))
                    .collect(Collectors.groupingBy(data -> {
                        LocalDateTime dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(data.getTimestamp()), ZoneId.of("Asia/Shanghai"));
                        switch (queryDTO.getType()) {
                            case "month":
                                return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM"));
                            case "week":
                                return String.format("%d W%02d",
                                        dateTime.get(WeekFields.ISO.weekBasedYear()),
                                        dateTime.get(WeekFields.ISO.weekOfWeekBasedYear()));
                            case "day":
                                return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                            case "hour":
                                return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:00"));
                            default:
                                return "unknown";
                        }
                    }));

            groupedData.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
                // 1. 获取当前组的数据
                List<ElectricityDataDTO> originalGroup = entry.getValue();
                // 2. 过滤掉组内值为0的数据
                List<ElectricityDataDTO> group = originalGroup.stream()
                        .filter(data -> data.getValue().compareTo(BigDecimal.ZERO) != 0)
                        .collect(Collectors.toList());
                if (group.size() > 1) {
                    ElectricityDataDTO firstData = group.get(0);
                    ElectricityDataDTO lastData = group.get(group.size() - 1);

                    BigDecimal diff = lastData.getValue().subtract(firstData.getValue());

                    if (diff.compareTo(BigDecimal.ZERO) < 0) {
                        diff = BigDecimal.ZERO;
                    }
                    energySumMap.put(entry.getKey(), diff.doubleValue());
                } else {
                    energySumMap.put(entry.getKey(), BigDecimal.ZERO.doubleValue());
                }
            });
            return energySumMap;
        }
    }

    /**
     * 通用的聚合计数方法，用于从 ES 索引中查询数据并按时间维度计数。
     *
     * @param index    ES 索引名称
     * @param queryDTO 查询条件
     * @return 聚合后的数据计数 Map
     * @throws IOException
     */
    private Map<String, Long> getAggregatedCounts(String index, ElectricityQueryDTO queryDTO) throws IOException {
        SearchRequest searchRequest = buildSearchRequest(index, queryDTO, null);
        List<SkuProcessedDataDTO> dataList = parseData(searchRequest, SkuProcessedDataDTO.class);

        Map<String, Long> batchCountMap = new HashMap<>();
        for (SkuProcessedDataDTO data : dataList) {
            if (data.getTimestamp() != null && data.getPotNumber() != null && !data.getPotNumber().trim().isEmpty()) {
                String timeUnitKey = formatTimeUnit(data.getTimestamp(), queryDTO.getType());
                batchCountMap.merge(timeUnitKey, 1L, Long::sum);
            }
        }
        return batchCountMap;
    }

    /**
     * 通用的构建 ES Scroll 搜索请求方法。
     */
    private SearchRequest buildSearchRequest(String index, ElectricityQueryDTO queryDTO, String metric) {
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        sourceBuilder.size(1000);
        sourceBuilder.sort("timestamp");

        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
        if (queryDTO.getStartTime() != null && queryDTO.getEndTime() != null) {
            boolQuery.must(QueryBuilders.rangeQuery("timestamp")
                    .gte(queryDTO.getStartTime().getTime())
                    .lte(queryDTO.getEndTime().getTime()));
        }
        if (index.equals(ES_INDEX_ELECTRICITY)) {
            boolQuery.must(QueryBuilders.existsQuery("value"));
            //    boolQuery.must(QueryBuilders.rangeQuery("value").gt(0));
            if (metric != null && !metric.isEmpty()) {
                boolQuery.must(QueryBuilders.matchQuery("metric.keyword", metric));
            }
        }
        sourceBuilder.query(boolQuery);
        SearchRequest searchRequest = new SearchRequest(index);
        searchRequest.source(sourceBuilder);
        searchRequest.scroll(TimeValue.timeValueMinutes(1));
        return searchRequest;
    }

    /**
     * 格式化时间单位键。
     */
    private String formatTimeUnit(Long timestamp, String type) {
        LocalDateTime dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.of("Asia/Shanghai"));
        switch (type.toLowerCase()) {
            case "month":
                return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            case "week":
                return String.format("%d W%02d",
                        dateTime.get(WeekFields.ISO.weekBasedYear()),
                        dateTime.get(WeekFields.ISO.weekOfWeekBasedYear()));
            case "day":
                return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            case "hour":
                return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:00"));
            default:
                return "unknown";
        }
    }

    /**
     * 通用的解析 ES 响应方法，使用 Scroll API。
     */
    private <T> List<T> parseData(SearchRequest initialSearchRequest, Class<T> clazz) throws IOException {
        List<T> documents = new ArrayList<>();
        String scrollId = null;
        try {
            SearchResponse searchResponse = esClient.search(initialSearchRequest, RequestOptions.DEFAULT);
            scrollId = searchResponse.getScrollId();
            do {
                for (SearchHit hit : searchResponse.getHits().getHits()) {
                    documents.add(objectMapper.readValue(hit.getSourceAsString(), clazz));
                }
                if (searchResponse.getHits().getHits().length == 0) break;
                SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                scrollRequest.scroll(TimeValue.timeValueMinutes(1));
                searchResponse = esClient.scroll(scrollRequest, RequestOptions.DEFAULT);
                scrollId = searchResponse.getScrollId();
            } while (searchResponse.getHits().getHits().length > 0);
        } finally {
            if (scrollId != null) {
                ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
                clearScrollRequest.addScrollId(scrollId);
                esClient.clearScroll(clearScrollRequest, RequestOptions.DEFAULT);
            }
        }
        return documents;
    }
}