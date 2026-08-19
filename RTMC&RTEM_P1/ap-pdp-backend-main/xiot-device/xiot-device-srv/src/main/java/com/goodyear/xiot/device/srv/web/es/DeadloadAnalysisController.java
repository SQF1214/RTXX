package com.goodyear.xiot.device.srv.web.es;


import com.fasterxml.jackson.databind.ObjectMapper;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.store.job.SkuProcessedDataDTO;
import com.goodyear.xiot.device.srv.web.es.dto.*;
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
import org.elasticsearch.search.aggregations.bucket.composite.CompositeAggregation;
import org.elasticsearch.search.aggregations.bucket.composite.CompositeAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.composite.TermsValuesSourceBuilder;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/sku-analysis") // 根据您的API设计调整基础路径
public class DeadloadAnalysisController {

    private final RestHighLevelClient esClient;
    private final ObjectMapper objectMapper;
    private static final String ES_INDEX_SKU_PROCESSED = "device_metrics_electricity_ms_sku"; // 假设这是处理后的SKU数据的索引

    @Autowired // NOSONAR
    public DeadloadAnalysisController(RestHighLevelClient esClient, ObjectMapper objectMapper) {
        this.esClient = esClient;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取所有SKU列表（去重）
     * @param queryDTO 包含时间范围的查询条件
     * @return SKU列表
     * @throws IOException
     */
    @PostMapping("/list")
    public R<List<String>> getSkuList(@RequestBody SkuQueryDTO queryDTO) throws IOException {
        List<String> allSkuList = new ArrayList<>();
        Map<String, Object> afterKey = null; // 用于 composite aggregation 的分页键

        int aggregationBatchSize = 1000;

        do {
            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .size(0); // 设置 size 为 0，因为我们只关心聚合结果，不需要文档数据

            BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

            if (queryDTO.getStartTime() != null && queryDTO.getEndTime() != null) {
                // ****** 修改开始 ******
                // 使用传入的参数时间，不进行任何调整
                // 将 Date 对象转换为毫秒级时间戳
                boolQuery.must(QueryBuilders.rangeQuery("timestamp")
                        .gte(queryDTO.getStartTime().getTime()) // 直接使用传入的开始时间
                        .lte(queryDTO.getEndTime().getTime()));   // 直接使用传入的结束时间
                // ****** 修改结束 ******
            }else {
                boolQuery.must(QueryBuilders.matchAllQuery());
            }
            sourceBuilder.query(boolQuery);

            // 构建 Composite Aggregation
            // 确保 "sku.keyword" 是你用于 SKU 的 exact matching 字段
            CompositeAggregationBuilder compositeAggBuilder = AggregationBuilders.composite("sku_agg",
                    Collections.singletonList(
                            new TermsValuesSourceBuilder("sku").field("sku.keyword")
                    )
            ).size(aggregationBatchSize);

            if (afterKey != null) {
                compositeAggBuilder.aggregateAfter(afterKey); // 设置下一页的起始点
            }

            sourceBuilder.aggregation(compositeAggBuilder);

            // 创建搜索请求
            SearchRequest searchRequest = new SearchRequest(ES_INDEX_SKU_PROCESSED); // 替换为你的实际索引名称
            searchRequest.source(sourceBuilder);

            // 执行查询
            SearchResponse response = esClient.search(searchRequest, RequestOptions.DEFAULT);

            // 处理聚合结果
            CompositeAggregation compositeAgg = response.getAggregations().get("sku_agg");

            // 提取当前批次的 SKU 并添加到总列表中，同时过滤 null 或空字符串
            List<String> currentBatchSkus = compositeAgg.getBuckets().stream()
                    .map(bucket -> bucket.getKey().get("sku").toString()) // composite agg 的 key 是 Map
                    .filter(s -> s != null && !s.trim().isEmpty() && !"null".equalsIgnoreCase(s.trim()))
                    .collect(Collectors.toList());

            allSkuList.addAll(currentBatchSkus);

            // 获取下一页的 after_key
            afterKey = compositeAgg.afterKey();

            // 如果 afterKey 为 null，表示已经没有更多桶了，退出循环
        } while (afterKey != null && !allSkuList.isEmpty()); // 增加allSkuList.isEmpty()判断防止死循环

        return new R<>(R.SUCCESS,"查询成功", allSkuList.stream().distinct().collect(Collectors.toList())); // 确保返回的SKU是去重且有序的
    }

    @PostMapping("/deadload-analysis")
    public R<DeadloadAnalysisResult> getDeadloadAnalysis(@RequestBody SkuQueryDTO queryDTO) throws IOException {
        // 1. 构建基础查询
        SearchRequest searchRequest = buildInitialScrollSearchRequest(queryDTO);
        // 2. 执行ES查询
        // 3. 解析原始数据
        List<SkuProcessedDataDTO> batchDetails = parseProcessedData(searchRequest);

        DeadloadAnalysisResult result = new DeadloadAnalysisResult();
        result.setTableData(calculateTableData(batchDetails));
        result.setBarChartData(calculateBarChartData(batchDetails));
        result.setLineChartData(calculateLineChartData(batchDetails));

        return new R<>(R.SUCCESS, "查询成功", result);
    }

    /**
     * 计算折线图数据。
     * 直接将 SkuProcessedDataDTO 中的 sku, potNumber, chargeIdle, dischargeIdle 映射到 LineChartData。
     * LineChartData 的 batchNum 对应 SkuProcessedDataDTO 的 potNumber。
     * LineChartData 的 compoundName 对应 SkuProcessedDataDTO 的 sku。
     * LineChartData 的 chargeIdlePowerDuration 对应 SkuProcessedDataDTO 的 chargeIdle。
     * LineChartData 的 dischargeIdlePowerDuration 对应 SkuProcessedDataDTO 的 dischargeIdle。
     *
     * @param batchDetails 经过ES查询解析后的SKU处理数据列表
     * @return 包含折线图数据的列表
     */
    /**
     * 将 SkuProcessedDataDTO 列表转换为 LineChartData 列表。
     *
     * @param batchDetails 包含原始处理数据的列表。
     * @return 包含用于图表显示数据的列表。
     */
    private List<LineChartData> calculateLineChartData(List<SkuProcessedDataDTO> batchDetails) {
        // 1. 首先对输入列表进行非空和非空判断，如果为空则直接返回一个空列表，避免后续操作的空指针异常。
        if (batchDetails == null || batchDetails.isEmpty()) {
            return new ArrayList<>();
        }

        // 2. 创建一个新列表，用于存放转换后的 LineChartData 对象。
        List<LineChartData> lineChartDataList = new ArrayList<>();

        // 3. 使用传统的 for-each 循环遍历输入的 batchDetails 列表。
        for (SkuProcessedDataDTO data : batchDetails) {
            // 4. 在处理每个对象之前，进行数据校验。
            // 筛选掉任何一个关键字段为 null 的数据，确保数据的完整性。
            if (data.getPotNumber() != null &&
                    data.getSku() != null &&
                    data.getChargeIdle() != null &&
                    data.getDischargeIdle() != null &&
                    data.getChargeIdlePowerAvg() != null &&
                    data.getDischargeIdlePowerAvg() != null) {

                // 5. 创建一个新的 LineChartData 对象。
                LineChartData lineData = new LineChartData();

                // 6. 将 SkuProcessedDataDTO 中的数据映射到 LineChartData 对象中。
                lineData.setBatchNum(data.getPotNumber());
                lineData.setCompoundName(data.getSku());
                lineData.setChargeIdlePowerDuration(data.getChargeIdle());
                lineData.setDischargeIdlePowerDuration(data.getDischargeIdle());
                lineData.setChargeIdlePowerAvg(data.getChargeIdlePowerAvg());
                lineData.setDischargeIdlePowerAvg(data.getDischargeIdlePowerAvg());
                Long timestamp = data.getTimestamp();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                String formattedTime = sdf.format(timestamp);
                lineData.setTime(formattedTime);
                lineData.setRunNum(data.getRunNum());
                // 7. 将转换后的 LineChartData 对象添加到结果列表中。
                lineChartDataList.add(lineData);
            }
        }

        // 8. 循环结束后，返回包含所有有效数据的列表。
        return lineChartDataList;
    }

    /**
     * 计算柱状图数据。
     * 直接将 SkuProcessedDataDTO 中的 sku, potNumber, chargeTime, dischargeTime 映射到 BarChartData。
     * BarChartData 的 batchNum 对应 SkuProcessedDataDTO 的 potNumber。
     * BarChartData 的 compoundName 对应 SkuProcessedDataDTO 的 sku。
     * BarChartData 的 maxChargeTime 对应 SkuProcessedDataDTO 的 chargeTime。
     * BarChartData 的 maxDischargeTime 对应 SkuProcessedDataDTO 的 dischargeTime。
     *
     * @param batchDetails 经过ES查询解析后的SKU处理数据列表
     * @return 包含柱状图数据的列表
     */
    private List<BarChartData> calculateBarChartData(List<SkuProcessedDataDTO> batchDetails) {
        if (batchDetails == null || batchDetails.isEmpty()) {
            return new ArrayList<>();
        }

        return batchDetails.stream()
                .filter(data -> data.getPotNumber() != null && data.getSku() != null && data.getChargeTime() != null && data.getDischargeTime() != null)
                .map(data -> {
                    BarChartData barData = new BarChartData();
                    barData.setBatchNum(data.getPotNumber());
                    barData.setCompoundName(data.getSku());
                    barData.setMaxChargeTime(data.getChargeTime());
                    barData.setMaxDischargeTime(data.getDischargeTime());
                    Long timestamp = data.getTimestamp();
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    String formattedTime = sdf.format(timestamp);
                    barData.setTime(formattedTime);
                    barData.setRunNum(data.getRunNum());
                    return barData;
                })
                .collect(Collectors.toList());
    }

    /**
     * 计算表格数据。
     * 从 SkuProcessedDataDTO 列表中汇总各种统计数据，如总锅数、平均切换时间等。
     *
     * @param batchDetails 经过ES查询解析后的SKU处理数据列表
     * @return 包含表格数据的 TableData 对象
     */
    private TableData calculateTableData(List<SkuProcessedDataDTO> batchDetails) {
        TableData tableData = new TableData();

        if (batchDetails == null || batchDetails.isEmpty()) {
            // 如果没有提供详细数据，则返回默认或空的 TableData
            tableData.setTotalBatches(0);               // 总锅数
            tableData.setAvgSwitchTime(0.0);            // 平均切换时间
            tableData.setMinSwitchTime(0.0);            // 切换时间最小值
            tableData.setMaxSwitchTime(0.0);            // 切换时间最大值
            tableData.setAvgChargeTime(0.0);            // 平均投料时间
            tableData.setAvgDischargeTime(0.0);         // 平均换料时间
            tableData.setAvgIdleTime(0.0);              // 平均主电机空载时间
            tableData.setMaxIdlePower(0.0);             // 平均主电机空载功率最大值 - (上+下 最大值)
            tableData.setMinIdlePower(0.0);             // 平均主电机空载功率最小值 - (上+下 最小值)
            tableData.setMeanPlus2StdDev(0.0);          // 切换时间的标准差
            return tableData;
        }

        // 总锅数：计算不同的批次号数量
        tableData.setTotalBatches(batchDetails.size());

        // 切换时间：上料时间 (chargeTime) + 下料时间 (dischargeTime)
        List<Double> switchTimes = batchDetails.stream()
                .filter(data -> data.getChargeTime() != null && data.getDischargeTime() != null)
                .map(data -> data.getChargeTime() + data.getDischargeTime())
                .collect(Collectors.toList());

        if (!switchTimes.isEmpty()) {
            // 计算平均切换时间
            double meanSwitchTime = switchTimes.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            tableData.setAvgSwitchTime(meanSwitchTime);

            // 计算切换时间最小值
            tableData.setMinSwitchTime(switchTimes.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));

            // 计算切换时间最大值
            tableData.setMaxSwitchTime(switchTimes.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));

            // 计算标准差
            double sumOfSquaredDifferences = 0.0; // 初始化平方差的总和为0
            // 遍历 switchTimes 列表中的每一个切换时间值
            for (double val : switchTimes) {
                // 1. 计算当前切换时间 (val) 与平均切换时间 (meanSwitchTime) 之间的差值
                double difference = val - meanSwitchTime;
                // 2. 将这个差值进行平方
                double squaredDifference = difference * difference; // 或者使用 Math.pow(difference, 2)
                // 3. 将平方后的差值累加到总和中
                sumOfSquaredDifferences = sumOfSquaredDifferences + squaredDifference;
            }
            double variance = sumOfSquaredDifferences / switchTimes.size();
            double stdDev = Math.sqrt(variance);

            // 设置 meanPlus2StdDev 为切换时间的标准差
            tableData.setMeanPlus2StdDev(stdDev);
        } else {
            tableData.setAvgSwitchTime(0.0);
            tableData.setMinSwitchTime(0.0);
            tableData.setMaxSwitchTime(0.0);
            tableData.setMeanPlus2StdDev(0.0); // 如果没有切换时间数据，则标准差也为0.0
        }

        // 平均投料时间 (上料时间)
        tableData.setAvgChargeTime(batchDetails.stream()
                .mapToDouble(SkuProcessedDataDTO::getChargeTime) // 获取chargeTime
                .average() // 计算平均值
                .orElse(0.0)); // 如果没有数据则为0.0

        // 平均换料时间 (下料时间)
        tableData.setAvgDischargeTime(batchDetails.stream()
                .mapToDouble(SkuProcessedDataDTO::getDischargeTime) // 获取dischargeTime
                .average() // 计算平均值
                .orElse(0.0)); // 如果没有数据则为0.0

        // 平均主电机空载时间 (上料空载 + 下料空载 的平均值)
        List<Double> idleTimes = batchDetails.stream()
                .filter(data -> data.getChargeIdle() != null && data.getDischargeIdle() != null) // 过滤空值
                .map(data -> data.getChargeIdle() + data.getDischargeIdle()) // 空载时间是两者的和
                .collect(Collectors.toList());

        tableData.setAvgIdleTime(idleTimes.stream()
                .mapToDouble(Double::doubleValue)
                .average() // 计算平均值
                .orElse(0.0)); // 如果没有数据则为0.0

        // === 新增：计算 MaxIdlePower 和 MinIdlePower ===
        // 目标：计算每个批次的上料空载功率和下料空载功率之和，然后找到这些和的最大值和最小值
        List<Double> totalIdlePowers = batchDetails.stream()
                .filter(data -> data.getChargeIdlePowerAvg() != null && data.getDischargeIdlePowerAvg() != null)
                .map(data -> data.getChargeIdlePowerAvg() + data.getDischargeIdlePowerAvg())
                .collect(Collectors.toList());

        if (!totalIdlePowers.isEmpty()) {
            tableData.setMaxIdlePower(totalIdlePowers.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));
            tableData.setMinIdlePower(totalIdlePowers.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));
        } else {
            tableData.setMaxIdlePower(0.0);
            tableData.setMinIdlePower(0.0);
        }

        return tableData;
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

        if (queryDTO.getStartTime() != null && queryDTO.getEndTime() != null) {
            // ****** 修改开始 ******
            // 使用传入的参数时间，不进行任何调整
            // 将 Date 对象转换为毫秒级时间戳
            boolQuery.must(QueryBuilders.rangeQuery("timestamp")
                    .gte(queryDTO.getStartTime().getTime()) // 直接使用传入的开始时间
                    .lte(queryDTO.getEndTime().getTime()));   // 直接使用传入的结束时间
            // ****** 修改结束 ******
        }

        // 添加 SKU 过滤条件 (用于详情查询或特定SKU的总体查询)
        if (queryDTO.getCompoundName() != null && !queryDTO.getCompoundName().isEmpty()) {
            boolQuery.must(QueryBuilders.termQuery("sku.keyword", queryDTO.getCompoundName()));
        }

        // 添加 potNumber 过滤条件 (主要用于详情查询)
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
}