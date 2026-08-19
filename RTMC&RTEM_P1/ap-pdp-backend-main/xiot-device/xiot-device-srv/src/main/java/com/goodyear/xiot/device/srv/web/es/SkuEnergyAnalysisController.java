package com.goodyear.xiot.device.srv.web.es;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.goodyear.xiot.device.srv.web.es.dto.*;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.store.job.SkuProcessedDataDTO;
import com.goodyear.xiot.device.srv.web.es.dto.*;

import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.ClearScrollRequest;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.histogram.DateHistogramAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.histogram.DateHistogramInterval;
import org.elasticsearch.search.aggregations.bucket.histogram.Histogram;
import org.elasticsearch.search.aggregations.metrics.ExtendedStats;
import org.elasticsearch.search.aggregations.metrics.Max;
import org.elasticsearch.search.aggregations.metrics.Min;
import org.elasticsearch.search.aggregations.metrics.Stats;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/sku-energy-analysis")
public class SkuEnergyAnalysisController {

    private final RestHighLevelClient esClient;
    private final ObjectMapper objectMapper;
    private static final String ES_INDEX_SKU_PROCESSED = "device_metrics_electricity_ms_sku";

    @Autowired // NOSONAR
    public SkuEnergyAnalysisController(RestHighLevelClient esClient, ObjectMapper objectMapper) {
        this.esClient = esClient;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取SKU能耗分析数据，包括折线图数据和指标数据。
     * 折线图数据包含锅号和该锅号的能耗。
     * 指标数据包含总锅数、最大能耗、最小能耗、平均能耗以及能耗方差的两倍。
     *
     * @param queryDTO 包含SKU (compoundName) 和时间范围 (startTime, endTime) 的查询条件
     * @return 包含能耗分析结果的响应对象
     * @throws IOException 如果ES查询过程中发生IO错误
     */
    @PostMapping("/data")
    public R<SkuEnergyAnalysisResult> getSkuEnergyAnalysis(@RequestBody SkuQueryDTO queryDTO) throws IOException {
        SearchRequest searchRequest = buildInitialScrollSearchRequest(queryDTO);
        List<SkuProcessedDataDTO> processedDataList = parseProcessedData(searchRequest);

        SkuEnergyAnalysisResult result = new SkuEnergyAnalysisResult();
        List<EnergyLineChartData> lineChartData = new ArrayList<>();
        EnergyMetricsData metricsData = new EnergyMetricsData();

        if (processedDataList.isEmpty()) {
            result.setLineChartData(new ArrayList<>());
            metricsData.setTotalBatches(0);
            metricsData.setMaxEnergyConsumption(0.0);
            metricsData.setMinEnergyConsumption(0.0);
            metricsData.setAvgEnergyConsumption(0.0);
            metricsData.setEnergyVarianceTimesTwo(0.0);
            result.setMetricsData(metricsData);
            return new R<>(R.SUCCESS, "查询成功，无数据", result);
        }

        List<Double> energyConsumptionsForMetrics = new ArrayList<>();

        for (SkuProcessedDataDTO data : processedDataList) {
            if (data.getPotNumber() != null && !data.getPotNumber().trim().isEmpty() &&
                    data.getEnergy() != null) {
                double currentPotEnergy = data.getEnergy();
                energyConsumptionsForMetrics.add(currentPotEnergy);

                EnergyLineChartData lineData = new EnergyLineChartData();
                lineData.setBatchNum(data.getPotNumber());
                lineData.setEnergy(currentPotEnergy);
                lineData.setSku(data.getSku());
                Long timestamp = data.getTimestamp();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                String formattedTime = sdf.format(timestamp);
                lineData.setTime(formattedTime);
                lineData.setRunNum(data.getRunNum());
                lineChartData.add(lineData);
            }
        }

        result.setLineChartData(lineChartData);

        metricsData.setTotalBatches(processedDataList.size());

        if (!energyConsumptionsForMetrics.isEmpty()) {
            double sumEnergy = energyConsumptionsForMetrics.stream().mapToDouble(Double::doubleValue).sum();
            double avgEnergy = sumEnergy / energyConsumptionsForMetrics.size();
            metricsData.setAvgEnergyConsumption(avgEnergy);

            metricsData.setMaxEnergyConsumption(energyConsumptionsForMetrics.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));
            metricsData.setMinEnergyConsumption(energyConsumptionsForMetrics.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));

            double sumOfSquaredDifferences = 0.0;
            for (double val : energyConsumptionsForMetrics) {
                double difference = val - avgEnergy;
                sumOfSquaredDifferences += (difference * difference);
            }
            double variance = sumOfSquaredDifferences / energyConsumptionsForMetrics.size();
            metricsData.setEnergyVarianceTimesTwo(variance * 2);
        } else {
            metricsData.setMaxEnergyConsumption(0.0);
            metricsData.setMinEnergyConsumption(0.0);
            metricsData.setAvgEnergyConsumption(0.0);
            metricsData.setEnergyVarianceTimesTwo(0.0);
        }

        result.setMetricsData(metricsData);

        return new R<>(R.SUCCESS, "查询成功", result);
    }

    /**
     * 获取SKU能耗按时间维度（年/月/周/日）统计的指标和柱状图数据。
     * 该方法已修改，使用 Scroll API 获取所有数据，然后在 Java 代码中进行聚合和计算。
     *
     * @param queryDTO 包含时间范围 (startTime, endTime), SKU (compoundName) 和时间维度类型 (type: "year", "month", "week", "day") 的查询条件。
     * @return 包含聚合指标和柱状图数据的响应对象。
     * @throws IOException 如果ES查询过程中发生IO错误。
     */
    @PostMapping("/time")
    public R<SkuAggregatedEnergyResult> getAggregatedEnergyMetrics(@RequestBody SkuQueryDTO queryDTO) throws IOException {
        SkuAggregatedEnergyResult result = new SkuAggregatedEnergyResult();
        EnergyMetricsData overallMetrics = new EnergyMetricsData();
        List<AggregatedBarChartData> barChartData = new ArrayList<>();
        // 使用 Scroll API 获取所有匹配条件的文档
        SearchRequest searchRequest = buildInitialScrollSearchRequest(queryDTO);
        List<SkuProcessedDataDTO> processedDataList = parseProcessedData(searchRequest);

        if (processedDataList.isEmpty()) {
            result.setOverallMetrics(new EnergyMetricsData());
            result.setBarChartData(new ArrayList<>());
            return new R<>(R.SUCCESS, "查询成功，无数据", result);
        }

        // 1. 手动计算总体指标 (TotalBatches 和 EnergyVarianceTimesTwo 基于原始数据)
        List<Double> energyConsumptions = processedDataList.stream()
                .filter(d -> d.getEnergy() != null)
                .map(SkuProcessedDataDTO::getEnergy)
                .collect(Collectors.toList());

        if (!energyConsumptions.isEmpty()) {
            DoubleSummaryStatistics stats = energyConsumptions.stream().mapToDouble(Double::doubleValue).summaryStatistics();

            overallMetrics.setTotalBatches((int) stats.getCount());
            overallMetrics.setEnergyVarianceTimesTwo(0.0);
            overallMetrics.setAvgEnergyConsumption(stats.getAverage());
        } else {
            overallMetrics.setTotalBatches(0);
            overallMetrics.setEnergyVarianceTimesTwo(0.0);
            overallMetrics.setAvgEnergyConsumption(0.0);
        }
        // max, min, avg 将在 barChartData 计算完成后重新设置

        // 2. 手动进行时间维度聚合，同时存储锅号信息
        Map<String, List<AggregatedDataWithPot>> aggregatedData = new HashMap<>();
        DateTimeFormatter formatter;
        ZoneId zoneId = ZoneId.systemDefault(); // 假设使用系统默认时区

        switch (queryDTO.getType().toLowerCase()) {
            case "year":
                formatter = DateTimeFormatter.ofPattern("yyyy");
                break;
            case "month":
                formatter = DateTimeFormatter.ofPattern("yyyy-MM");
                break;
            case "week":
                // week的处理需要特别注意，不能简单地用 DateTimeFormatter
                formatter = null;
                break;
            case "day":
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                break;
            default:
                return new R<>(R.FAIL, "无效的聚合类型 (type)。支持的值为: year (年), month (月), week (周), day (日)。", null);
        }

        for (SkuProcessedDataDTO data : processedDataList) {
            if (data.getTimestamp() != null && data.getEnergy() != null) {
                Instant instant = Instant.ofEpochMilli(data.getTimestamp()); // 修正：从 Date 获取毫秒
                ZonedDateTime zonedDateTime = instant.atZone(zoneId);
                String timeUnitKey;

                if ("week".equalsIgnoreCase(queryDTO.getType())) {
                    WeekFields weekFields = WeekFields.of(Locale.CHINA);
                    int year = zonedDateTime.get(weekFields.weekBasedYear());
                    int week = zonedDateTime.get(weekFields.weekOfWeekBasedYear());
                    timeUnitKey = String.format("%d-W%02d", year, week);
                } else {
                    timeUnitKey = zonedDateTime.format(formatter);
                }

                AggregatedDataWithPot potData = new AggregatedDataWithPot(data.getPotNumber(), data.getEnergy());
                aggregatedData.computeIfAbsent(timeUnitKey, k -> new ArrayList<>()).add(potData);
            }
        }

        // 3. 计算每个时间单位的平均能耗和对应的锅号数量
        for (Map.Entry<String, List<AggregatedDataWithPot>> entry : aggregatedData.entrySet()) {
            double averageEnergy = entry.getValue().stream().mapToDouble(AggregatedDataWithPot::getEnergy).average().orElse(0.0);
            Long potCount = entry.getValue().stream()
                    .map(AggregatedDataWithPot::getPotNumber)
                    .filter(Objects::nonNull)
                    .count(); // 统计所有锅数，不进行去重

            AggregatedBarChartData barData = new AggregatedBarChartData();
            barData.setTimeUnit(entry.getKey());
            barData.setAverageEnergy(averageEnergy);
            barData.setBatchNums(potCount); // 假设 AggregatedBarChartData 有 setBatchNums 方法来存储锅数
            barChartData.add(barData);
        }

        // 4. 对结果进行排序
        result.setBarChartData(barChartData.stream()
                .sorted(Comparator.comparing(AggregatedBarChartData::getTimeUnit))
                .collect(Collectors.toList()));

        // 【修改开始】使用 AverageEnergy 去计算 overallMetrics 最大最小平均
        List<Double> averageEnergiesFromBars = barChartData.stream()
                .map(AggregatedBarChartData::getAverageEnergy)
                .filter(Objects::nonNull) // 过滤掉可能为 null 的平均能耗
                .collect(Collectors.toList());

        if (!averageEnergiesFromBars.isEmpty()) {
            DoubleSummaryStatistics avgStats = averageEnergiesFromBars.stream().mapToDouble(Double::doubleValue).summaryStatistics();
            overallMetrics.setMaxEnergyConsumption(avgStats.getMax());
            overallMetrics.setMinEnergyConsumption(avgStats.getMin());
           // overallMetrics.setAvgEnergyConsumption(avgStats.getAverage());
        } else {
            // 如果 barChartData 为空，或者所有平均能耗都为 null，则设置默认值
            overallMetrics.setMaxEnergyConsumption(0.0);
            overallMetrics.setMinEnergyConsumption(0.0);
           // overallMetrics.setAvgEnergyConsumption(0.0);
        }
        result.setOverallMetrics(overallMetrics); // 设置更新后的 overallMetrics

        return new R<>(R.SUCCESS, "查询成功", result);
    }


    /**
     * 构建初始的 Scroll API 搜索请求。
     * 用于从 ES_INDEX_SKU_PROCESSED 索引获取 SkuProcessedDataDTO 数据。
     *
     * @param queryDTO 查询条件，包含时间范围、SKU、potNumber等。
     * @return SearchRequest
     */
    private SearchRequest buildInitialScrollSearchRequest(SkuQueryDTO queryDTO) {
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        sourceBuilder.size(1000); // 每次 Scroll 请求获取的文档数量
        sourceBuilder.sort("timestamp"); // 对结果进行排序，这对于 Scroll API 和后续处理很有用

        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

        // 添加时间范围条件
        if (queryDTO.getStartTime() != null && queryDTO.getEndTime() != null) {
            // ****** 修改开始 ******
            // 使用传入的参数时间，不进行任何调整
            // 将 Date 对象转换为毫秒级时间戳
            boolQuery.must(QueryBuilders.rangeQuery("timestamp")
                    .gte(queryDTO.getStartTime().getTime()) // 直接使用传入的开始时间
                    .lte(queryDTO.getEndTime().getTime()));   // 直接使用传入的结束时间
            // ****** 修改结束 ******
        }

        // 添加 SKU 过滤条件 (使用 sku.keyword 匹配 SkuProcessedDataDTO 的 sku 字段)
        if (queryDTO.getCompoundName() != null && !queryDTO.getCompoundName().isEmpty()) {
            boolQuery.must(QueryBuilders.termQuery("sku.keyword", queryDTO.getCompoundName()));
        }

        // 添加 potNumber 过滤条件 (使用 potNumber.keyword 匹配 SkuProcessedDataDTO 的 potNumber 字段)
        if (queryDTO.getBatchNum() != null && !queryDTO.getBatchNum().isEmpty()) {
            boolQuery.must(QueryBuilders.termQuery("potNumber.keyword", queryDTO.getBatchNum()));
        }

        sourceBuilder.query(boolQuery);

        SearchRequest searchRequest = new SearchRequest(ES_INDEX_SKU_PROCESSED);
        searchRequest.source(sourceBuilder);
        searchRequest.scroll(TimeValue.timeValueMinutes(1)); // 设置 Scroll 上下文过期时间

        return searchRequest;
    }

    /**
     * 解析 SearchResponse，使用 Scroll API 获取所有 SkuProcessedDataDTO。
     *
     * @param initialSearchRequest 初始的搜索请求
     * @return 包含所有 SkuProcessedDataDTO 的列表
     * @throws IOException
     */
    private List<SkuProcessedDataDTO> parseProcessedData(SearchRequest initialSearchRequest) throws IOException {
        List<SkuProcessedDataDTO> documents = new ArrayList<>();
        String scrollId = null;

        try {
            SearchResponse searchResponse = esClient.search(initialSearchRequest, RequestOptions.DEFAULT);
            scrollId = searchResponse.getScrollId();

            do {
                for (SearchHit hit : searchResponse.getHits().getHits()) {
                    documents.add(objectMapper.readValue(hit.getSourceAsString(), SkuProcessedDataDTO.class));
                }

                if (searchResponse.getHits().getHits().length == 0) {
                    break;
                }

                SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                scrollRequest.scroll(TimeValue.timeValueMinutes(1)); // 保持 Scroll 上下文活跃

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

    /**
     * 用于存储聚合数据和对应的锅号的内部类。
     */
    private static class AggregatedDataWithPot {
        private final String potNumber;
        private final double energy;

        public AggregatedDataWithPot(String potNumber, double energy) {
            this.potNumber = potNumber;
            this.energy = energy;
        }

        public String getPotNumber() {
            return potNumber;
        }

        public double getEnergy() {
            return energy;
        }
    }
}
