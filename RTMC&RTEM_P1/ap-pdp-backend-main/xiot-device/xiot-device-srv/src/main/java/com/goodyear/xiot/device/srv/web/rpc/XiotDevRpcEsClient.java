package com.goodyear.xiot.device.srv.web.rpc;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.dto.es.*;
import com.goodyear.xiot.device.api.service.IDevRcpEsApi;
import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import com.goodyear.xiot.device.srv.service.SkuAvgEnergyTableService;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import io.swagger.annotations.Api;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.RangeQueryBuilder;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static freemarker.template.utility.DateUtil.UTC;

/**
 * @className: XiotDevRpcClient
 * @package: com.goodyear.xiot.device.srv.web.rpc
 * @author: fred
 * @date: 2021/12/22 15:56
 */
@RestController
@Api(tags = "rpc远程调用控制器")
public class XiotDevRpcEsClient implements IDevRcpEsApi {

    @Resource
    private SkuAvgEnergyTableService skuAvgEnergyTableService;

    private final RestHighLevelClient esClient; // 注入或初始化Elasticsearch客户端

    public XiotDevRpcEsClient(RestHighLevelClient esClient) {
        this.esClient = esClient;
    }

    @Override
    public R<List<DeviceMetricData>> queryDeviceMetrics(
            @RequestParam("index") String index,
            @RequestBody DeviceMetricsQuery query) {

        try {
            SearchResponse response = executeSearch(index, query);
            List<DeviceMetricData> result = parseSearchResponse(response);
            return new R<>(R.SUCCESS, "查询成功", result);
        } catch (IOException e) {
            return new R<>(R.FAIL, "ES查询失败: " + e.getMessage(), null);
        }
    }

    @Override
    public R<List<SkuMetricData>> querySkuMetrics(
            @RequestParam("index") String index,
            @RequestBody SkuMetricsQuery query) {
        try {
            SearchResponse response = executeSkuSearch(index, query);
            List<SkuMetricData> result = parseSkuSearchResponse(response);
            return new R<>(R.SUCCESS, "查询成功", result);
        } catch (IOException e) {
            return new R<>(R.FAIL, "ES查询失败: " + e.getMessage(), null);
        }
    }

    @Override
    public R<SkuAvgEnergyTableVo> getSkuAvgEnergyBySku(String sku) {
        SkuAvgEnergyTable result = skuAvgEnergyTableService.getOne(
                new LambdaQueryWrapper<SkuAvgEnergyTable>()
                        .eq(SkuAvgEnergyTable::getSku, sku)
//                        .eq(SkuAvgEnergyTable::getEndDate, LocalDate.now())
                        .eq(SkuAvgEnergyTable::getEndDate, LocalDate.now().minusDays(1))
        );
        SkuAvgEnergyTableVo skuAvgEnergyTableVo = new SkuAvgEnergyTableVo();
        BeanUtil.copyProperties(result,skuAvgEnergyTableVo);
        return new R<>(skuAvgEnergyTableVo);
    }
    @Override
    public R<List<VibrationData>> queryVibrationMetrics(@RequestParam("index") String index, @RequestBody VibrationMetricsQuery query) {
        try {
            SearchResponse response = executeVibrationSearch(index, query);
            List<VibrationData> result = parseVibrationSearchResponse(response);
            return new R<>(R.SUCCESS, "查询成功", result);
        } catch (IOException e) {
            return new R<>(R.FAIL, "ES查询失败: " + e.getMessage(), null);
        }
    }

    /**
     * 根据 VibrationMetricsQuery 构建并执行 ES 振动数据查询
     * 修正：查询时考虑 ES 中 timestamp 为东八区时间
     * @param index ES索引名称
     * @param query 查询参数 (fromTime, toTime 应为东八区时间)
     * @return ES查询结果
     * @throws IOException
     */
    public SearchResponse executeVibrationSearch(String index, VibrationMetricsQuery query) throws IOException {
        SearchRequest searchRequest = new SearchRequest(index);
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
        if (query.getFromTime() != null || query.getToTime() != null) {
            RangeQueryBuilder rangeQuery = QueryBuilders.rangeQuery("timestamp");

            if (query.getFromTime() != null) {
                long fromTimeMs = query.getFromTime().getTime();
                rangeQuery.gt(fromTimeMs);
            }
            if (query.getToTime() != null) {
                long toTimeMs = query.getToTime().getTime();
                rangeQuery.lte(toTimeMs);
            }
            boolQuery.must(rangeQuery);
        }

        // 2. 字段精确匹配
        addTermQueryIfNotNull(boolQuery, "deviceNo", query.getDeviceNo());
        addTermQueryIfNotNull(boolQuery, "productNo", query.getProductNo());
        addTermQueryIfNotNull(boolQuery, "channel", query.getChannel());
        sourceBuilder.query(boolQuery);

        // 3. 排序
        if (query.getOrderBy() != null && query.getOrder() != null) {
            Set<String> textFieldsRequiringKeyword = new HashSet<>(Arrays.asList(
                    "DateTime", "channel", "deviceNo", "location", "productNo", "result1", "result2", "time"
            ));

            String orderByField = query.getOrderBy();
            String finalOrderByField = orderByField;

            // 如果排序字段是 text 类型，则自动添加 .keyword
            if (textFieldsRequiringKeyword.contains(orderByField)) {
                finalOrderByField = orderByField + ".keyword";
            }
            SortOrder sortOrder = "asc".equalsIgnoreCase(query.getOrder()) ? SortOrder.ASC : SortOrder.DESC;
            sourceBuilder.sort(finalOrderByField, sortOrder);
        } else {
            // 默认按时间戳降序排序，最新的在前
            sourceBuilder.sort("timestamp", SortOrder.DESC);
        }

        // 4. 分页
        if (query.getFrom() != null && query.getSize() != null) {
            sourceBuilder.from(query.getFrom());
            sourceBuilder.size(query.getSize());
        } else {
            // 如果未指定分页，默认取前10条
            sourceBuilder.size(10);
        }

        sourceBuilder.timeout(new TimeValue(600, TimeUnit.SECONDS));
        searchRequest.source(sourceBuilder);

        return esClient.search(searchRequest, RequestOptions.DEFAULT);
    }
    /**
     * 解析 ES 振动查询结果为 VibrationData 列表
     * 修正：解析时将 ES 中的时间字段视为东八区时间
     * @param response ES查询响应
     * @return VibrationData列表
     */
    public List<VibrationData> parseVibrationSearchResponse(SearchResponse response) {
        List<VibrationData> result = new ArrayList<>();
        for (SearchHit hit : response.getHits().getHits()) {
            Map<String, Object> sourceAsMap = hit.getSourceAsMap();
            VibrationData data = new VibrationData();

            // 设置元数据
            data.setId(hit.getId());

            // 设置业务字段，注意类型转换
            data.setAlarm2(((Number) sourceAsMap.getOrDefault("alarm2", 0.0)).floatValue());
            data.setAlarm1(((Number) sourceAsMap.getOrDefault("alarm1", 0.0)).floatValue());
            data.setChannel((String) sourceAsMap.get("channel"));
            data.setLocation((String) sourceAsMap.get("location"));

            data.setDeviceNo((String) sourceAsMap.get("deviceNo"));
            data.setResult3(((Number) sourceAsMap.getOrDefault("result3", 0.0)).floatValue());
            data.setResult2((String) sourceAsMap.get("result2"));
            data.setProductNo((String) sourceAsMap.get("productNo"));
            data.setResult1((String) sourceAsMap.get("result1"));

            String timeStr = (String) sourceAsMap.get("time");
            String dateTimeStr = (String) sourceAsMap.get("DateTime");
            Long timestampObj = (Long) sourceAsMap.get("timestamp");
            data.setDateTime(dateTimeStr);
            data.setTime(timeStr);
            data.setTimestamp(timestampObj);

            result.add(data);
        }
        return result;
    }
    @Resource
    private ElasticSearchUtil esUtil;

    public SearchResponse executeSearch(String index, DeviceMetricsQuery query) throws IOException {
        SearchRequest searchRequest = new SearchRequest(index);
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();

        // Build the main query
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery()
                .must(buildTimeRangeQuery(query))
                .must(buildConditionQuery(query));

        sourceBuilder.query(boolQuery)
                .from((query.getPageNumber() - 1) * query.getPageSize())
                .size(query.getPageSize())
                .sort(query.getSortField(),
                        query.getSortAscending() ? SortOrder.ASC : SortOrder.DESC)
                .timeout(new TimeValue(600, TimeUnit.SECONDS));
        searchRequest.source(sourceBuilder);
        //  return esUtil.search(index, sourceBuilder);
        return esClient.search(searchRequest, RequestOptions.DEFAULT);
    }
    private static final DateTimeFormatter CUSTOM_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    public RangeQueryBuilder buildTimeRangeQuery(DeviceMetricsQuery query) {

        // 将 Date 类型转换为 ZonedDateTime 类型
        ZonedDateTime startTime = null;
        if (query.getStartTime() != null) {
            startTime = query.getStartTime().toInstant().atZone(ZoneId.of("UTC"));
        }

        ZonedDateTime endTime = null;
        if (query.getEndTime() != null) {
            endTime = query.getEndTime().toInstant().atZone(ZoneId.of("UTC"));
        }

        if (Objects.equals(query.getProductNo(), "EXT3LINEINPROD")) {
            RangeQueryBuilder rangeQuery = QueryBuilders.rangeQuery("timestamp");
            rangeQuery.gte(query.getStartTimestamp());
            rangeQuery.lte(query.getEndTimestamp());
            return rangeQuery;
        } else {
            RangeQueryBuilder rangeQuery = QueryBuilders.rangeQuery("DateTime").timeZone("UTC");

            if (startTime != null) {
                rangeQuery.gte(startTime.toInstant().toString());
            }
            if (endTime != null) {
                rangeQuery.lte(endTime.toInstant().toString());
            }
            return rangeQuery;
        }
    }

    private BoolQueryBuilder buildConditionQuery(DeviceMetricsQuery query) {
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

        // Add term queries for exact matches
        addTermQueryIfNotNull(boolQuery, "area", query.getArea());
        addTermQueryIfNotNull(boolQuery, "subPartName", query.getSubPartName());
        addTermQueryIfNotNull(boolQuery, "metric", query.getMetric());
        addTermQueryIfNotNull(boolQuery, "plant", query.getPlant());
        addTermQueryIfNotNull(boolQuery, "mu", query.getMu());
        addTermQueryIfNotNull(boolQuery, "equipmentName", query.getEquipmentName());
        addTermQueryIfNotNull(boolQuery, "deviceNo", query.getDeviceNo());
        addTermQueryIfNotNull(boolQuery, "productNo", query.getProductNo());

        // Add range query for value if specified
        if (query.getMinValue() != null || query.getMaxValue() != null) {
            RangeQueryBuilder valueRange = QueryBuilders.rangeQuery("value");
            if (query.getMinValue() != null) {
                valueRange.gte(query.getMinValue());
            }
            if (query.getMaxValue() != null) {
                valueRange.lte(query.getMaxValue());
            }
            boolQuery.must(valueRange);
        }

        return boolQuery;
    }

    private void addTermQueryIfNotNull(BoolQueryBuilder boolQuery, String fieldName, String value) {
        if (value != null && !value.isEmpty()) {
            boolQuery.must(QueryBuilders.termQuery(fieldName + ".keyword", value));
        }
    }

    public List<DeviceMetricData> parseSearchResponse(SearchResponse response) {
        List<DeviceMetricData> result = new ArrayList<>();
        for (SearchHit hit : response.getHits().getHits()) {
            DeviceMetricData data = new DeviceMetricData();

            // 设置元数据
            data.setId(hit.getId());
            data.setScore(hit.getScore());

            // 设置业务字段
            data.setArea((String) hit.getSourceAsMap().get("area"));
            data.setSubPartName((String) hit.getSourceAsMap().get("subPartName"));
            data.setMetric((String) hit.getSourceAsMap().get("metric"));
            data.setPlant((String) hit.getSourceAsMap().get("plant"));
            data.setMu((String) hit.getSourceAsMap().get("mu"));
            data.setEquipmentName((String) hit.getSourceAsMap().get("equipmentName"));
            data.setDeviceNo((String) hit.getSourceAsMap().get("deviceNo"));
            data.setValue(convertToString(hit.getSourceAsMap().get("value")));
            data.setEquipmentPartName((String) hit.getSourceAsMap().get("equipmentPartName"));
            data.setProductNo((String) hit.getSourceAsMap().get("productNo"));
            data.setLineInProd((Integer) hit.getSourceAsMap().get("Line_in_prod"));

            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
            isoFormat.setTimeZone(UTC);

            SimpleDateFormat compactFormat = new SimpleDateFormat("yyyyMMddHHmmss");
            compactFormat.setTimeZone(UTC);

            String dateTimeStr = (String) hit.getSourceAsMap().get("DateTime");

            if (dateTimeStr != null) {
                try {
                    data.setDateTime(isoFormat.parse(dateTimeStr)); // First, try the ISO format
                } catch (ParseException e) {
                    // If ISO format parsing fails, try the compact format
                    try {
                        data.setDateTime(compactFormat.parse(dateTimeStr));
                    } catch (ParseException e2) {
                        // If both fail, throw a new exception with a more descriptive message
                        throw new RuntimeException("Failed to parse date string with either format: " + dateTimeStr, e2);
                    }
                }
            }
            // 处理日期时间字段
            Object timestamp = hit.getSourceAsMap().get("timestamp");
            if (timestamp != null) {
                data.setTimestamp(timestamp instanceof Long ? (Long) timestamp : Long.parseLong(timestamp.toString()));
            }

            result.add(data);
        }
        return result;
    }

    private String convertToString(Object value) {
        if (value == null) {
            return null;
        }

        // 处理各种可能的数值类型
        if (value instanceof Integer) {
            return String.valueOf((Integer) value);
        } else if (value instanceof Double) {
            // 控制小数位数（可选）
            BigDecimal bigDecimalValue = new BigDecimal(value.toString());
            return bigDecimalValue.toPlainString();
        } else if (value instanceof Long) {
            return String.valueOf((Long) value);
        } else if (value instanceof Float) {
            return String.valueOf((Float) value);
        } else if (value instanceof String) {
            return (String) value; // 如果已经是字符串
        } else {
            // 其他类型转为字符串
            return value.toString();
        }
    }

    /**
     * 根据 SkuMetricsQuery 构建并执行 ES 查询
     *
     * @param index ES索引名称
     * @param query 查询参数
     * @return ES查询结果
     * @throws IOException
     */
    public SearchResponse executeSkuSearch(String index, SkuMetricsQuery query) throws IOException {
        SearchRequest searchRequest = new SearchRequest(index);
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

        // 时间范围查询
        if (query.getFromTime() != null || query.getToTime() != null) {
            RangeQueryBuilder rangeQuery = QueryBuilders.rangeQuery("timestamp");
            if (query.getFromTime() != null) {
                rangeQuery.gt(query.getFromTime());
            }
            if (query.getToTime() != null) {
                rangeQuery.lte(query.getToTime());
            }
            boolQuery.must(rangeQuery);
        }

        // 字段精确匹配
        addTermQueryIfNotNull(boolQuery, "sku", query.getSku());
        addTermQueryIfNotNull(boolQuery, "potNumber", query.getPotNumber());

        // 其他过滤条件（如果 SkuMetricsQuery 中有的话）
        if (query.getFilter() != null && !query.getFilter().isEmpty()) {
            query.getFilter().forEach((key, value) -> addTermQueryIfNotNull(boolQuery, key, value.toString()));
        }

        sourceBuilder.query(boolQuery);

        // 排序
        if (query.getOrderBy() != null && query.getOrder() != null) {
            SortOrder sortOrder = "asc".equalsIgnoreCase(query.getOrder()) ? SortOrder.ASC : SortOrder.DESC;
            sourceBuilder.sort(query.getOrderBy(), sortOrder);
        }

        // 分页
        if (query.getFrom() != null && query.getSize() != null) {
            sourceBuilder.from(query.getFrom());
            sourceBuilder.size(query.getSize());
        }

        sourceBuilder.timeout(new TimeValue(600, TimeUnit.SECONDS));
        searchRequest.source(sourceBuilder);

        return esClient.search(searchRequest, RequestOptions.DEFAULT);
    }

    /**
     * 解析 ES 查询结果为 SkuMetricData 列表
     *
     * @param response ES查询响应
     * @return SkuMetricData列表
     */
    public List<SkuMetricData> parseSkuSearchResponse(SearchResponse response) {
        List<SkuMetricData> result = new ArrayList<>();
        for (SearchHit hit : response.getHits().getHits()) {
            Map<String, Object> sourceAsMap = hit.getSourceAsMap();
            SkuMetricData data = new SkuMetricData();

            data.setSku((String) sourceAsMap.get("sku"));
            data.setPotNumber((String) sourceAsMap.get("potNumber"));
            data.setEnergy(new BigDecimal(convertToString(sourceAsMap.get("energy"))));
            data.setTimestamp((Long) sourceAsMap.get("timestamp"));
            data.setChargeTime((Double) sourceAsMap.get("chargeTime"));
            data.setDischargeTime((Double) sourceAsMap.get("dischargeTime"));
            data.setChargeIdle((Double) sourceAsMap.get("chargeIdle"));
            data.setDischargeIdle((Double) sourceAsMap.get("dischargeIdle"));
            data.setRunNum(convertNumberToLong(sourceAsMap.get("runNum")));

            result.add(data);
        }
        return result;
    }

    private Long convertNumberToLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Long) {
            return (Long) value;
        } else if (value instanceof Integer) {
            return ((Integer) value).longValue();
        } else if (value instanceof Double) {
            return ((Double) value).longValue();
        }
        return null;
    }
}