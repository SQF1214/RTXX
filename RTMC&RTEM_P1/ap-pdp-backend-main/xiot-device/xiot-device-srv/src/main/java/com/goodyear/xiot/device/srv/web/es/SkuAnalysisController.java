package com.goodyear.xiot.device.srv.web.es;

import com.goodyear.xiot.device.srv.web.es.dto.*;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.web.es.dto.*;
import org.apache.commons.lang3.StringUtils;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.MultiBucketsAggregation;
import org.elasticsearch.search.aggregations.bucket.composite.CompositeAggregation;
import org.elasticsearch.search.aggregations.bucket.composite.CompositeAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.composite.TermsValuesSourceBuilder;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/test/sku-analysis")
public class SkuAnalysisController {

    private final RestHighLevelClient esClient;

    public SkuAnalysisController(RestHighLevelClient esClient) {
        this.esClient = esClient;
    }

    /**
     * 查询SKU列表
     *
     * @param queryDTO 查询参数(可选时间范围)
     * @return SKU列表
     */
    @PostMapping("/list")
    public R<List<String>> getSkuList(@RequestBody SkuQueryDTO queryDTO) throws IOException {
        List<String> allSkuList = new ArrayList<>();
        Map<String, Object> afterKey = null; // 用于 composite aggregation 的分页键

        // 定义每次聚合查询返回的桶数量，可以根据需要调整，但不能过大导致内存问题
        // 对于 composite 聚合，这个 size 指的是每个批次返回的桶的数量
        int aggregationBatchSize = 1000;

        // 循环直到获取所有聚合桶
        do {
            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .size(0); // 设置 size 为 0，因为我们只关心聚合结果，不需要文档数据

            // 添加时间范围条件(如果传入了时间范围)
            if (queryDTO.getStartTime() != null && queryDTO.getEndTime() != null) {
                sourceBuilder.query(QueryBuilders.rangeQuery("DateTime")
                        .gte(queryDTO.getStartTime())
                        .lte(queryDTO.getEndTime()));
            } else {
                sourceBuilder.query(QueryBuilders.matchAllQuery());
            }

            // 构建 Composite Aggregation
            // 确保 "compoundName.keyword" 是你用于 SKU 的 exact matching 字段
            CompositeAggregationBuilder compositeAggBuilder = AggregationBuilders.composite("sku_agg",
                    Collections.singletonList(
                            new TermsValuesSourceBuilder("sku").field("compoundName.keyword")
                    )
            ).size(aggregationBatchSize);

            if (afterKey != null) {
                compositeAggBuilder.aggregateAfter(afterKey); // 设置下一页的起始点
            }

            sourceBuilder.aggregation(compositeAggBuilder);

            // 创建搜索请求
            SearchRequest searchRequest = new SearchRequest("device_metrics_electricity_ms") // 替换为你的实际索引名称
                    .source(sourceBuilder);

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
        } while (afterKey != null);
        return new R<>(R.SUCCESS, "查询成功", allSkuList);
    }

    @PostMapping("/deadload-analysis")
    public R<DeadloadAnalysisResult> getDeadloadAnalysis(@RequestBody SkuQueryDTO queryDTO) throws IOException {
        // 1. 构建基础查询
        SearchRequest searchRequest = buildInitialScrollSearchRequest(queryDTO,"3");

        // 2. 执行ES查询
        SearchResponse response = esClient.search(searchRequest, RequestOptions.DEFAULT);

        // 3. 解析原始数据
        List<SkuBatchDetailDTO> batchDetails = parseBatchDetails(response);

        DeadloadAnalysisResult result = new DeadloadAnalysisResult();
        result.setTableData(calculateTableData(batchDetails));
        result.setBarChartData(calculateBarChartData(batchDetails));
        result.setLineChartData(calculateLineChartData(batchDetails));

        return new R<>(R.SUCCESS, "查询成功", result);
    }

    /**
     * 清理 SkuBatchDetailDTO 列表中的脏数据。
     * 清理规则包括：
     * 1. 移除锅号 (batchNum) 为 "0" 或 "999" 的数据。
     * 2. 对于相同的 SKU (compoundName) 和锅号 (batchNum) 组合，如果数据条数少于 10 条，则移除该组合下的所有数据。
     *
     * @param batchDetails 原始的 SkuBatchDetailDTO 列表。
     * @return 清理后的 SkuBatchDetailDTO 列表。
     */
    public static List<SkuBatchDetailDTO> cleanDirtyData(List<SkuBatchDetailDTO> batchDetails) {
        // 步骤 1: 过滤掉锅号为 "0" 或 "999" 的数据
        List<SkuBatchDetailDTO> filteredByBatchNum = batchDetails.stream()
                .filter(dto -> !"0".equals(dto.getBatchNum()) && !"999".equals(dto.getBatchNum()))
                .collect(Collectors.toList());

        // 步骤 2: 按 SKU (compoundName) 和锅号 (batchNum) 进行分组，然后过滤掉数量少于 10 条的组
        // 使用 compoundName 和 batchNum 拼接作为 Map 的键，例如 "SKU_批次号"
        Map<String, List<SkuBatchDetailDTO>> groupedBySkuAndBatch = filteredByBatchNum.stream()
                .collect(Collectors.groupingBy(dto -> dto.getCompoundName() + "_" + dto.getBatchNum()));

        // 从分组后的 Map 中获取所有的值（即 SkuBatchDetailDTO 列表），
        // 过滤掉那些列表大小小于 10 的组，
        // 然后将剩余的列表扁平化（flat map）成一个单一的 SkuBatchDetailDTO 流，
        // 最后收集到新的列表中。
        return groupedBySkuAndBatch.values().stream()
                .filter(group -> group.size() >= 10) // 过滤掉条数小于 10 的组
                .flatMap(List::stream) // 将每个组（List）中的元素扁平化到主流中
                .collect(Collectors.toList()); // 收集为新的列表
    }

    // 构建基础查询条件 - 已修改以支持可选过滤
//    private SearchRequest buildBaseSearchRequest(SkuQueryDTO queryDTO) {
//        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
//
//        // 时间范围条件 - 如果传入了时间范围，总是添加
//        if (queryDTO.getStartTime() != null && queryDTO.getEndTime() != null) {
//            boolQuery.must(QueryBuilders.rangeQuery("DateTime")
//                    .gte(queryDTO.getStartTime())
//                    .lte(queryDTO.getEndTime()));
//        }
//
//        // SKU 和 BatchNum 过滤逻辑
//        // 1. 如果 compoundName 不为空，则添加 compoundName 过滤
//        if (StringUtils.isNotBlank(queryDTO.getCompoundName())) {
//            boolQuery.must(QueryBuilders.termQuery("compoundName.keyword", queryDTO.getCompoundName()));
//
//            // 2. 如果 compoundName 不为空，且 batchNum 不为空，则添加 batchNum 过滤
//            if (StringUtils.isNotBlank(queryDTO.getBatchNum())) {
//                // 注意：这里假设 batchNum 在ES中是数字类型，所以直接传入字符串"0"也会被ES内部转换为数字0进行匹配。
//                // 如果batchNum在ES中是keyword类型，需要确保传入的“0”、“1”、“2”等是字符串形式。
//                // 根据你之前的反馈，batchNum实际只有1和2，且你希望查不到0时返回空，所以这里使用数字查询通常没问题。
//                boolQuery.must(QueryBuilders.termQuery("batchNum", queryDTO.getBatchNum()));
//            }
//            // 3. 如果 compoundName 不为空，但 batchNum 为空，则不添加 batchNum 过滤，默认查询该SKU下所有锅号
//        }
//        // 4. 如果 compoundName 为空，则不添加 compoundName 过滤，默认查询所有SKU（也不需要添加batchNum过滤）
//        return new SearchRequest("device_metrics_electricity_ms")
//                .source(new SearchSourceBuilder()
//                        .sort("timestamp", SortOrder.DESC)
//                        .query(boolQuery)
//                        .size(10000)); // 设置足够大的size以获取所有需要分析的数据
//    }
    private SearchRequest buildInitialScrollSearchRequest(SkuQueryDTO queryDTO, String scrollTimeout) {
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

        if (queryDTO.getStartTime() != null && queryDTO.getEndTime() != null) {
            boolQuery.must(QueryBuilders.rangeQuery("DateTime")
                    .gte(queryDTO.getStartTime())
                    .lte(queryDTO.getEndTime()));
        }

        if (StringUtils.isNotBlank(queryDTO.getCompoundName())) {
            boolQuery.must(QueryBuilders.termQuery("compoundName.keyword", queryDTO.getCompoundName()));
            if (StringUtils.isNotBlank(queryDTO.getBatchNum())) {
                boolQuery.must(QueryBuilders.termQuery("batchNum", queryDTO.getBatchNum()));
            }
        }

        SearchRequest searchRequest = new SearchRequest("device_metrics_electricity_ms");
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        searchSourceBuilder.sort("timestamp", SortOrder.DESC);
        searchSourceBuilder.query(boolQuery);
        searchSourceBuilder.size(1000);
        searchRequest.source(searchSourceBuilder);
        searchRequest.scroll(TimeValue.timeValueMinutes(5));

        return searchRequest;
    }
    // 解析批次详情数据
    private List<SkuBatchDetailDTO> parseBatchDetails(SearchResponse response) {
        return Arrays.stream(response.getHits().getHits())
                .map(hit -> {
                    Map<String, Object> source = hit.getSourceAsMap();
                    SkuBatchDetailDTO dto = new SkuBatchDetailDTO();
                    // 这里 Long.parseLong(source.get("batchNum").toString()) 确保了即使批号是字符串"1", "2"也能正确解析为Long
                    dto.setBatchNum(String.valueOf(Long.parseLong(source.get("batchNum").toString())));

                    // 处理 dischargeTime 可能为 null 或 0 的情况
                    Object dischargeTimeObj = source.get("dischargeTime");
                    if (dischargeTimeObj != null) {
                        dto.setDischargeTime(Double.parseDouble(dischargeTimeObj.toString()));
                    } else {
                        dto.setDischargeTime(0.0); // 默认值为 0.0
                    }

                    dto.setChargeTime(Double.parseDouble(source.get("chargeTime").toString()));
                    dto.setMixerPower(Integer.parseInt(source.get("mixerPower").toString()));
                    dto.setCompoundName(String.valueOf(source.get("compoundName")));
                    dto.setTimestamp(Long.parseLong(source.get("timestamp").toString()));
                    dto.setDateTime(new Date(Long.parseLong(source.get("timestamp").toString())));
                    return dto;
                })
                .collect(Collectors.toList());
    }

    // 计算表格数据 (已根据你的最新 DTO 和逻辑修改)
    private TableData calculateTableData(List<SkuBatchDetailDTO> batchDetails) {
        TableData table = new TableData();

        // 1. 先按compoundName分组，再按batchNum分组
        Map<String, Map<String, List<SkuBatchDetailDTO>>> skuBatchGroups = batchDetails.stream()
                .collect(Collectors.groupingBy(
                        SkuBatchDetailDTO::getCompoundName,
                        Collectors.groupingBy(SkuBatchDetailDTO::getBatchNum)
                ));

        // 2. 计算总锅数（所有SKU下的所有锅号）
        table.setTotalBatches(skuBatchGroups.values().stream()
                .mapToInt(Map::size)
                .sum());

        // 3. 计算投料时间统计 (avgChargeTime) 和 换料时间统计 (avgDischargeTime)
        // 按照“同一锅中取最大值，再对所有锅的这些最大值求平均”的逻辑修改
        List<Double> maxChargeTimesPerBatch = new ArrayList<>();
        List<Double> maxDischargeTimesPerBatch = new ArrayList<>();

        skuBatchGroups.forEach((sku, batchMap) -> {
            batchMap.forEach((batchNum, records) -> {
                double maxCharge = records.stream()
                        .mapToDouble(SkuBatchDetailDTO::getChargeTime)
                        .max().orElse(0);
                double maxDischarge = records.stream()
                        .mapToDouble(SkuBatchDetailDTO::getDischargeTime)
                        .max().orElse(0);

                if (maxCharge > 0) { // 只有当有实际投料时间时才加入
                    maxChargeTimesPerBatch.add(maxCharge);
                }
                if (maxDischarge > 0) { // 只有当有实际换料时间时才加入
                    maxDischargeTimesPerBatch.add(maxDischarge);
                }
            });
        });

        table.setAvgChargeTime(maxChargeTimesPerBatch.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        table.setAvgDischargeTime(maxDischargeTimesPerBatch.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));


        // 4. 计算切换时间（按锅号计算）：MaxChargeTime + MaxDischargeTime
        List<Double> switchTimes = new ArrayList<>();
        skuBatchGroups.forEach((sku, batchMap) -> {
            batchMap.forEach((batchNum, records) -> {
                double maxCharge = records.stream()
                        .mapToDouble(SkuBatchDetailDTO::getChargeTime)
                        .max().orElse(0);
                double maxDischarge = records.stream()
                        .mapToDouble(SkuBatchDetailDTO::getDischargeTime)
                        .max().orElse(0);
                // 确保至少有数据才计算切换时间
                if (maxCharge > 0 || maxDischarge > 0) {
                    switchTimes.add(maxCharge + maxDischarge);
                }
            });
        });

        DoubleSummaryStatistics switchStats = switchTimes.stream()
                .mapToDouble(Double::doubleValue)
                .summaryStatistics();
        table.setAvgSwitchTime(switchStats.getAverage());
        table.setMinSwitchTime(switchStats.getMin());
        table.setMaxSwitchTime(switchStats.getMax());

        // --- 计算平均主电机空载时间 (avgIdleTime) ---
        List<Double> idleDurationsPerBatch = new ArrayList<>();
        skuBatchGroups.forEach((sku, batchMap) -> {
            batchMap.forEach((batchNum, records) -> {
                // 过滤出符合空载条件的记录：dischargeTime > 0 且 mixerPower < 100
                List<SkuBatchDetailDTO> idleRecords = records.stream()
                        .filter(d -> d.getDischargeTime() > 0 && d.getMixerPower() < 100)
                        .sorted(Comparator.comparing(SkuBatchDetailDTO::getDateTime))
                        .collect(Collectors.toList());

                if (!idleRecords.isEmpty()) {
                    Date idleStart = idleRecords.get(0).getDateTime();
                    Date idleEnd = idleRecords.get(idleRecords.size() - 1).getDateTime();
                    // 计算每个锅号的空载持续时间（秒）
                    idleDurationsPerBatch.add((idleEnd.getTime() - idleStart.getTime()) / 1000.0);
                }
            });
        });

        if (!idleDurationsPerBatch.isEmpty()) {
            table.setAvgIdleTime(idleDurationsPerBatch.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        } else {
            table.setAvgIdleTime(0.0);
        }
        // ------------------------------------

        // 5. 空载功率统计（功率<100） - 这里的最大最小值是针对所有符合空载条件的记录
        // 如果需要按锅号计算最大最小值再求平均，则需要类似 charge/discharge time 的处理
        DoubleSummaryStatistics idlePowerStats = batchDetails.stream()
                .filter(d -> d.getMixerPower() < 100)
                .mapToDouble(SkuBatchDetailDTO::getMixerPower)
                .summaryStatistics();

        // 根据 DTO 字段名进行映射
        table.setMaxIdlePower(idlePowerStats.getMax()); // 所有空载功率的整体最大值
        table.setMinIdlePower(idlePowerStats.getMin()); // 所有空载功率的整体最小值

        // 6. 计算2倍标准差+均值 (针对切换时间)
        if (switchStats.getCount() > 0) {
            double avg = switchStats.getAverage();
            long count = switchStats.getCount();
            // 重新思考：DoubleSummaryStatistics 没有直接提供 sumOfSquares,
            // 所以你需要回到原始数据或者在计算 summaryStatistics 之前就准备好平方和。
            // 如果你只有 summaryStatistics 对象，你无法直接计算标准差，因为缺少每个值的平方。

            // 1. 计算每个值与平均值的差的平方和
            double sumOfSquaredDifferencesForSwitch = switchTimes.stream()
                    .mapToDouble(value -> Math.pow(value - avg, 2))
                    .sum();

            // 2. 计算总体方差
            double populationVarianceForSwitch = sumOfSquaredDifferencesForSwitch / count;

            // 3. 计算总体标准差
            double populationStdDevForSwitch = Math.sqrt(populationVarianceForSwitch);

            // 4. 计算 2 倍标准差
            double twoTimesStdDevForSwitch = 2 * populationStdDevForSwitch;

            // 你可以将这个值存储到你需要的地方，例如：
            table.setMeanPlus2StdDev(twoTimesStdDevForSwitch);

        } else {
            // 如果没有数据，则标准差为0
            table.setMeanPlus2StdDev(0.0);

        }
        return table;
    }

    // 计算柱状图数据
    private List<BarChartData> calculateBarChartData(List<SkuBatchDetailDTO> batchDetails) {
        // 1. 先按compoundName分组，再按batchNum分组
        Map<String, Map<String, List<SkuBatchDetailDTO>>> groupedBySkuAndBatch = batchDetails.stream()
                .collect(Collectors.groupingBy(
                        SkuBatchDetailDTO::getCompoundName,
                        Collectors.groupingBy(SkuBatchDetailDTO::getBatchNum)
                ));

        // 2. 构建返回数据
        List<BarChartData> result = new ArrayList<>();

        groupedBySkuAndBatch.forEach((sku, batchMap) -> {
            batchMap.forEach((batchNum, records) -> {
                BarChartData data = new BarChartData();
                data.setCompoundName(sku);
                data.setBatchNum(batchNum);
                data.setMaxChargeTime(records.stream()
                        .mapToDouble(SkuBatchDetailDTO::getChargeTime)
                        .max().orElse(0));
                data.setMaxDischargeTime(records.stream()
                        .mapToDouble(SkuBatchDetailDTO::getDischargeTime)
                        .max().orElse(0));
                result.add(data);
            });
        });
// 对 result 列表进行排序
        Collections.sort(result, (d1, d2) -> {
            // 1. 首先根据 compoundName 排序 (字符串自然排序)
            int compoundNameComparison = d1.getCompoundName().compareTo(d2.getCompoundName());

            // 如果 compoundName 相同，则进一步根据 batchNum 进行数字排序
            if (compoundNameComparison == 0) {
                try {
                    // 尝试将 batchNum 解析为 Long 进行数字比较
                    Long batchNum1 = Long.parseLong(d1.getBatchNum());
                    Long batchNum2 = Long.parseLong(d2.getBatchNum());
                    return batchNum1.compareTo(batchNum2); // 从小到大排序
                } catch (NumberFormatException e) {
                    // 如果 batchNum 并非纯数字，回退到字符串的字典序比较，
                    // 并在实际应用中考虑日志记录或异常处理。
                    System.err.println("Warning: batchNum '" + d1.getBatchNum() + "' or '" + d2.getBatchNum() + "' is not a valid number. Falling back to string comparison for batchNum.");
                    return d1.getBatchNum().compareTo(d2.getBatchNum());
                }
            }
            return compoundNameComparison;
        });
        return result;
    }

    // 计算折线图数据 (已根据你的最新逻辑修改)
    private List<LineChartData> calculateLineChartData(List<SkuBatchDetailDTO> batchDetails) {
        // 1. 先按compoundName分组，再按batchNum分组
        Map<String, Map<String, List<SkuBatchDetailDTO>>> groupedBySkuAndBatch = batchDetails.stream()
                .collect(Collectors.groupingBy(
                        SkuBatchDetailDTO::getCompoundName,
                        Collectors.groupingBy(SkuBatchDetailDTO::getBatchNum)
                ));

        // 2. 构建返回数据
        List<LineChartData> result = new ArrayList<>();

        groupedBySkuAndBatch.forEach((sku, batchMap) -> {
            batchMap.forEach((batchNum, records) -> {
                LineChartData data = new LineChartData();
                data.setCompoundName(sku);
                data.setBatchNum(batchNum);

                // --- 上料空载持续时间计算 ---
                // 逻辑: 同一锅内 timestamp 排序后的所有记录中，最早 timestamp 和最晚 timestamp 的差值
                // 逻辑: 第一行时间戳 到 第一个功率最大 的时间差
                if (!records.isEmpty()) {
                    List<SkuBatchDetailDTO> sortedRecords = records.stream()
                            .sorted(Comparator.comparing(SkuBatchDetailDTO::getDateTime))
                            .collect(Collectors.toList());

                    Date earliestTime = sortedRecords.get(0).getDateTime();
                    Date latestTime = sortedRecords.get(sortedRecords.size() - 1).getDateTime();

                    data.setChargeIdlePowerDuration((latestTime.getTime() - earliestTime.getTime()) / 1000.0);
                } else {
                    data.setChargeIdlePowerDuration(0.0);
                }
//sku 锅号 最后的时间 上料时间 下料时间
                // --- 下料空载持续时间计算 ---
                // 逻辑: 同一锅内 timestamp 排序后，第一个 dischargeTime > 0 且 mixerPower < 100
                // 的记录的 timestamp 开始，到所有符合条件的记录中，最晚的 timestamp 结束的时间差。
                // 逻辑: 按顺序 找非0的dis 功率<100 时间差
                List<SkuBatchDetailDTO> dischargeIdleRecords = records.stream()
                        .filter(d -> d.getDischargeTime() > 0 && d.getMixerPower() < 100)
                        .sorted(Comparator.comparing(SkuBatchDetailDTO::getDateTime))
                        .collect(Collectors.toList());

                if (!dischargeIdleRecords.isEmpty()) {
                    Date dischargeStartTime = dischargeIdleRecords.get(0).getDateTime();
                    Date dischargeEndTime = dischargeIdleRecords.get(dischargeIdleRecords.size() - 1).getDateTime();
                    data.setDischargeIdlePowerDuration((dischargeEndTime.getTime() - dischargeStartTime.getTime()) / 1000.0);
                } else {
                    data.setDischargeIdlePowerDuration(0.0);
                }

                result.add(data);
            });
        });
        Collections.sort(result, (d1, d2) -> {
            // 1. 首先根据 compoundName 排序 (字符串自然排序)
            int compoundNameComparison = d1.getCompoundName().compareTo(d2.getCompoundName());

            // 如果 compoundName 相同，则进一步根据 batchNum 进行数字排序
            if (compoundNameComparison == 0) {
                try {
                    // 尝试将 batchNum 解析为 Long 进行数字比较
                    Long batchNum1 = Long.parseLong(d1.getBatchNum());
                    Long batchNum2 = Long.parseLong(d2.getBatchNum());
                    return batchNum1.compareTo(batchNum2); // 从小到大排序
                } catch (NumberFormatException e) {
                    // 如果 batchNum 并非纯数字，回退到字符串的字典序比较，
                    // 并在实际应用中考虑日志记录或异常处理。
                    System.err.println("Warning: batchNum '" + d1.getBatchNum() + "' or '" + d2.getBatchNum() + "' is not a valid number. Falling back to string comparison for batchNum.");
                    return d1.getBatchNum().compareTo(d2.getBatchNum());
                }
            }
            return compoundNameComparison;
        });
        return result;
    }
}