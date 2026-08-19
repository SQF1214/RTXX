package com.goodyear.xiot.device.srv.store.hisdata.es;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdModelMapper;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.constant.ESStoreStrategyEnum;
import com.goodyear.xiot.device.srv.base.constant.HistoryEnum;
import com.goodyear.xiot.device.srv.base.constant.ZSConstant;
import com.goodyear.xiot.device.srv.base.dto.TimeSeriesData;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdModelMapper;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.store.service.IMetaDataService;
import com.goodyear.xiot.device.srv.util.DeviceUtils;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.http.util.EntityUtils;
import org.elasticsearch.action.bulk.BulkProcessor;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.search.ClearScrollRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.client.ResponseException;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.Scroll;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.Aggregations;
import org.elasticsearch.search.aggregations.BucketOrder;
import org.elasticsearch.search.aggregations.bucket.histogram.DateHistogramAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.histogram.Histogram;
import org.elasticsearch.search.aggregations.bucket.histogram.ParsedDateHistogram;
import org.elasticsearch.search.aggregations.bucket.terms.ParsedLongTerms;
import org.elasticsearch.search.aggregations.bucket.terms.ParsedStringTerms;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.ParsedAvg;
import org.elasticsearch.search.aggregations.metrics.ParsedTopHits;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/11/30 23:33
 **/
@Lazy
@Configuration
@Slf4j
public class ElasticDataStorageEngine implements HisDataStorageEngine {
    private static final int DEFAULT_MAX_RESULT_WINDOW = 100000;
    public BulkProcessor bulkProcessor;
    @Resource
    private ElasticSearchUtil esUtil;
    public final ThreadLocal<BulkProcessor> bulkProcessorThreadLocal = ThreadLocal.withInitial(() -> esUtil.createBulkProcessor());
    @Resource
    @Lazy
    private IMetaDataService metaDataService;
    @Resource
    @Lazy
    private ProdUtils prodUtils;
    @Resource
    @Lazy
    private XiotDevProdModelMapper prodModelMapper;
    @Value("${spring.elasticsearch.rest.storage-strategy}")
    private ESStoreStrategyEnum storeStrategy;

    private static String getEsPropIndex(String tenantId, String productNo) {
        return "property_{tenantId}_{productNo}".replace("{tenantId}", tenantId).replace("{productNo}", productNo).toLowerCase();
    }

    private static String getEsEventIndex(String tenantId, String productNo, String eventSign) {
        return "event_{tenantId}_{productNo}_{eventSign}".replace("{tenantId}", tenantId).replace("{productNo}", productNo).replace("{eventSign}", eventSign).toLowerCase();
    }

    /**
     * @param dto
     * @param properties
     * @param hits
     * @return 返回泛型 <时间，上报数据>
     */
    private static Map<String, JSONObject> getTTMap(XiotDevDeviceDto dto, Map<String, JSONObject> properties, SearchHit[] hits) {
        Map<String, JSONObject> ttmap = new TreeMap<>();
        for (SearchHit hit : hits) {
            Map<String, Object> sourceAsMap = hit.getSourceAsMap();
            Long timestamp = (Long) sourceAsMap.get(TIME_FIELD);
            LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault());
            String timeKey = time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            JSONObject currentMetric = properties.get(sourceAsMap.get("metric").toString());
            if (currentMetric != null) {
                ttmap.putIfAbsent(timeKey, new JSONObject());
                String keyName = currentMetric.getString(MetaDataConstant.MODEL_NAME);
                ttmap.get(timeKey).put(keyName, sourceAsMap.getOrDefault("numValue", sourceAsMap.get("value")));
                extraAddForZH(keyName, ttmap.get(timeKey), dto);
            }
        }
        return ttmap;
    }

    /**
     * @param resVo
     * @param properties
     * @param hits
     * @return 返回泛型 <时间，<设备编码，上报数据>>
     */
    private static Map<String, Map<String, JSONObject>> convertSearchHitToMap(DeviceHistoryShareResVo resVo, Map<String, JSONObject> properties, SearchHit[] hits) {
        Map<String, Map<String, JSONObject>> ttttmap = new TreeMap<>();
        for (SearchHit hit : hits) {
            Map<String, Object> sourceAsMap = hit.getSourceAsMap();
            Long timestamp = (Long) sourceAsMap.get(TIME_FIELD);
            LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault());
            String deviceNo = (String) sourceAsMap.get("deviceNo");
            Map<String, JSONObject> temRes = ttttmap.computeIfAbsent(time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), k -> new HashMap<>());
            JSONObject currentMetric = properties.get(sourceAsMap.get("metric").toString());
            if (currentMetric != null) {
                temRes.putIfAbsent(deviceNo, new JSONObject());
                String keyName = currentMetric.getString(MetaDataConstant.MODEL_NAME);
                temRes.get(deviceNo).put(keyName, sourceAsMap.getOrDefault("numValue", sourceAsMap.get("value")));
                extraAddForZH(keyName, temRes.get(deviceNo), resVo.getDtoMap().get(deviceNo));
            }
        }
        return ttttmap;
    }

    private static void extraAddForZH(String keyName, JSONObject jsonObject, XiotDevDeviceDto dto) {
        if (ZSConstant.SOURCE_NAME.equals(keyName)) jsonObject.remove(keyName);
        if (keyName.equals(ZSConstant.SSYW)) {
            Double yw = jsonObject.getDouble(ZSConstant.SSYW);
            if (dto.getY0000z() != null) {
                jsonObject.put(ZSConstant.ZJGC, BigDecimal.valueOf(yw + dto.getY0000z()).setScale(3, RoundingMode.HALF_UP));
            }
            if (dto.getY0000h() != null) {
                jsonObject.put(ZSConstant.HJGC, BigDecimal.valueOf(yw + dto.getY0000h()).setScale(3, RoundingMode.HALF_UP));
            }
        }
    }

    @Override
    public void saveBatch(String metric, List<TimeSeriesData> dataList) {
        if (StrUtil.isNotBlank(metric)) {
            for (TimeSeriesData timeSeriesData : dataList) {
                Map<String, Object> source = timeSeriesData.getData();
                source.put(TIME_FIELD, timeSeriesData.getTimestamp());
                IndexRequest request = new IndexRequest(metric).source(source);
                request.setPipeline(getPipelineName());
                //bulkProcessorThreadLocal.get().add(request);
                bulkProcessor.add(request);
            }
        }
    }

    @Override
    public String getPropMetric(String tenantId, String prodNo) {
        return getEsPropIndex(tenantId, prodNo);
    }

    @Override
    public String getEventMetric(String tenantId, String productNo, String eventSign) {
        return getEsEventIndex(tenantId, productNo, eventSign);
    }

    @Override
    public void registerMetaData(String tenantId, String prodNo) {
        JSONObject metaData = metaDataService.getMetaData(tenantId, prodNo);
        String storePolicy = metaData.getJSONObject(MetaDataConstant.METADATA_TYPE_PROFILES).getString(MetaDataConstant.MODEL_STORE_POLICY);
        String propIndex = getPropMetric(tenantId, prodNo);
        //行式存储结构固定，不需要修改
        if (storePolicy == null || DeviceConstant.ROW_STORE_POLICY.equals(storePolicy)) {
            //创建属性index
            if (!esUtil.ifExists(propIndex)) {
                esUtil.createIndex(getStoreStrategyIndex(propIndex), esUtil.getPropMappingBuilder());
            }
            //列式存储可根据物模型新增字段
        } else if (DeviceConstant.COLUMN_STORE_POLICY.equals(storePolicy)) {
            List<JSONObject> propColumns = metaData.getJSONArray(MetaDataConstant.METADATA_TYPE_PROPERTY).toJavaList(JSONObject.class);
            //创建属性index
            esUtil.createIndex(getStoreStrategyIndex(propIndex), propColumns, true);
        }
        //创建事件index
        List<JSONObject> events = metaData.getJSONArray(MetaDataConstant.METADATA_TYPE_EVENT).toJavaList(JSONObject.class);
        events.forEach(e -> {
            String eventIndex = getEventMetric(tenantId, prodNo, e.getString(MetaDataConstant.MODEL_METRIC));
            List<JSONObject> eventColumns = e.getJSONArray(MetaDataConstant.MODEL_OUTPUT_DATA).toJavaList(JSONObject.class);
            //没有的话创建事件index
            esUtil.createIndex(getStoreStrategyIndex(eventIndex), eventColumns, false);
        });
    }

    /**
     * 创建当天的 index
     *
     * @param index
     * @return
     */
    private String getStoreStrategyIndex(String index) {
        String format = "";
        switch (storeStrategy) {
            case DAY: {
                format = "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern(ESStoreStrategyEnum.DAY.getFormat()));
                break;
            }
            case MONTH: {
                format = "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern(ESStoreStrategyEnum.MONTH.getFormat()));
                break;
            }
            case YEAR: {
                format = "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern(ESStoreStrategyEnum.YEAR.getFormat()));
                break;
            }
            case NONE:
            default:
                break;
        }
        return index + format;
    }

    /**
     * 创建接下来一周的index
     *
     * @param index
     * @param consumer
     */
    private void getStoreStrategyIndex(String index, Consumer<String> consumer) {
        String format;
        switch (storeStrategy) {
            case DAY: {
                //提前创建未来一周的index
                for (int i = 1; i < 8; i++) {
                    format = "_" + LocalDateTime.now().plusDays(i).format(DateTimeFormatter.ofPattern(ESStoreStrategyEnum.DAY.getFormat()));
                    if (consumer != null) consumer.accept(index + format);
                }
                break;
            }
            case MONTH: {
                format = "_" + LocalDateTime.now().plusDays(7).format(DateTimeFormatter.ofPattern(ESStoreStrategyEnum.MONTH.getFormat()));
                if (consumer != null) consumer.accept(index + format);
                break;
            }
            case YEAR: {
                format = "_" + LocalDateTime.now().plusDays(7).format(DateTimeFormatter.ofPattern(ESStoreStrategyEnum.YEAR.getFormat()));
                if (consumer != null) consumer.accept(index + format);
                break;
            }
            case NONE:
            default:
                if (consumer != null) consumer.accept(index);
                break;
        }
    }

    @Override
    public Page<DeviceEventVo> getDeviceEventVoPage(Page<DeviceEventVo> page, DeviceEventDto eventDto) {
        String tenantId = BizContext.getTenantIdAsString();
        List<String> fieldsSource = Arrays.asList(TIME_FIELD, "deviceNo", "eventType", "eventName");
        List<DeviceEventVo> list = new ArrayList<>();
        String esIndex = getEventMetric(tenantId, eventDto.getProdNo(), "*");
        if (CharSequenceUtil.isNotBlank(eventDto.getEventSign())) {
            esIndex = getEventMetric(tenantId, eventDto.getProdNo(), eventDto.getEventSign());
        }
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        //获取数据总条数
        searchSourceBuilder.trackTotalHits(true);
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        boolQueryBuilder.must(QueryBuilders.termQuery("deviceNo", eventDto.getDeviceNo()));
        searchSourceBuilder.query(boolQueryBuilder);
        searchSourceBuilder.size((int) page.getSize());
        searchSourceBuilder.from((int) ((page.getCurrent() - 1) * page.getSize()));
        searchSourceBuilder.sort(TIME_FIELD, SortOrder.DESC);
        if (CharSequenceUtil.isNotBlank(eventDto.getEventType())) {
            boolQueryBuilder.must(QueryBuilders.termQuery("eventType", eventDto.getEventType()));
        }
        if (eventDto.getTimeType() != null) {
            long start, end = System.currentTimeMillis();
            switch (eventDto.getTimeType()) {
                case 0:
                    ZoneId zone = ZoneId.systemDefault();
                    start = eventDto.getStartTime().atZone(zone).toInstant().toEpochMilli();
                    end = eventDto.getEndTime().atZone(zone).toInstant().toEpochMilli();
                    break;
                case 1:
                    start = end - 60 * 60 * 1000L;
                    break;
                case 2:
                    start = end - 24 * 60 * 60 * 1000L;
                    break;
                case 3:
                    start = end - 7 * 24 * 60 * 60 * 1000L;
                    break;
                default:
                    throw new IllegalArgumentException("传入错误的timetype");
            }
            boolQueryBuilder.filter(QueryBuilders.rangeQuery(TIME_FIELD).lt(end).gte(start));
        }
        SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
        SearchHit[] hits = response.getHits().getHits();
        for (SearchHit hit : hits) {
            DeviceEventVo deviceEventVo = new DeviceEventVo();
            String index = hit.getIndex();
            String eventSign = index.split("_")[3];
            Map<String, Object> map = hit.getSourceAsMap();
            Instant instant = Instant.ofEpochMilli(Long.parseLong(map.get(TIME_FIELD).toString()));
            deviceEventVo.setTime(LocalDateTime.ofInstant(instant, ZoneId.systemDefault()));
            deviceEventVo.setDeviceNo(map.get("deviceNo").toString());
            deviceEventVo.setEventName(map.get("eventName").toString());
            deviceEventVo.setEventSign(eventSign);
            List<DeviceEventVo.EventVo> eventOutput = deviceEventVo.getEventOutput();
            deviceEventVo.setEventType(map.get("eventType").toString());
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (!fieldsSource.contains(entry.getKey())) {
                    eventOutput.add(new DeviceEventVo.EventVo(entry.getKey(), entry.getValue()));
                }
            }
            list.add(deviceEventVo);
        }
        page.setTotal(response.getHits().getTotalHits().value); // NOSONAR
        page.setRecords(list);
        return page;
    }

    @Override
    public List<XiotDevProdModuleDataVo> getPropDataPage(DeviceHistoryResVo resVo) {
        String tenantId = BizContext.getTenantIdAsString();
        String storagePolicy = prodUtils.getStoragePolicy(tenantId, resVo.getProdNo());
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            String esIndex = getPropMetric(tenantId, resVo.getProdNo()) + "*";
            SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
            searchSourceBuilder.trackTotalHits(true);
            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termQuery("deviceNo", resVo.getDevNo())).must(QueryBuilders.termQuery("metric", resVo.getSign()));
            long start, end = System.currentTimeMillis();
            switch (resVo.getType()) {
                case 1:
                    start = end - 24 * 60 * 60 * 1000L;
                    break;
                case 2:
                    start = end - 3 * 24 * 60 * 60 * 1000L;
                    break;
                case 3:
                    start = end - 7 * 24 * 60 * 60 * 1000L;
                    break;
                default:
                    throw new IllegalArgumentException("传入错误的type");
            }
            queryBuilder.filter(QueryBuilders.rangeQuery(TIME_FIELD).lt(end).gte(start));
            //设置排序
            searchSourceBuilder.sort(TIME_FIELD, SortOrder.ASC);
            searchSourceBuilder.query(queryBuilder);
            long count = esUtil.count(esIndex, queryBuilder);
            searchSourceBuilder.from(0);
            searchSourceBuilder.size(count > DEFAULT_MAX_RESULT_WINDOW ? DEFAULT_MAX_RESULT_WINDOW : (int) count);
            //设置query 查询条件
            SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
            List<XiotDevProdModuleDataVo> list = new ArrayList<>();
            for (SearchHit hit : response.getInternalResponse().hits().getHits()) {
                Map<String, Object> sourceAsMap = hit.getSourceAsMap();
                XiotDevProdModuleDataVo dataVo = new XiotDevProdModuleDataVo();
                dataVo.setMetric(sourceAsMap.get("metric") + "");
                dataVo.setValue(sourceAsMap.get("value"));
                dataVo.setTimestamp((Long) sourceAsMap.get(TIME_FIELD));
                list.add(dataVo);
            }
            return list;
        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            throw new UnsupportedOperationException("列式存储策略 getPropDataPage 暂未实现");
        }
        throw new UnsupportedOperationException("其他存储策略 getPropDataPage 暂未实现");
    }

    @Override
    public List<JSONObject> getPropDataGraph(DeviceHistoryResVo2 resVo, XiotDevDeviceDto dto) {
        Map<String, List<JSONObject>> historyData = getHistoryDataForOneProd(DeviceUtils.convertResVo(resVo, dto), true);
        return historyData.get(resVo.getDevNo());
    }

    @Override
    public Map<String, List<JSONObject>> getHistoryDataForOneProd(DeviceHistoryShareResVo resVo, boolean chartReturn) {
        validateParamForGetPropData(resVo);
        String tenantId = BizContext.getTenantIdAsString();
        Map<String, List<JSONObject>> result = new HashMap<>();
        List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, resVo.getProdNo());
        Map<String, JSONObject> properties = prodUtils.getModelPropMetricCache(modelProperties.stream());
        String esIndex = getPropMetric(tenantId, resVo.getProdNo()) + "*";
        Long start = resVo.getStart().toEpochSecond(ZoneOffset.of("+8")) * 1000L;
        Long end = resVo.getEnd().toEpochSecond(ZoneOffset.of("+8")) * 1000L;
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        searchSourceBuilder.trackTotalHits(true);
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termsQuery("deviceNo", resVo.getDevNos()));
        queryBuilder.filter(QueryBuilders.rangeQuery(TIME_FIELD).lt(end).gte(start));
        searchSourceBuilder.sort(TIME_FIELD, SortOrder.DESC);
        searchSourceBuilder.query(queryBuilder);
        String storagePolicy = prodUtils.getStoragePolicy(tenantId, resVo.getProdNo());
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            Set<String> metrics;
            if (chartReturn) {
                metrics = modelProperties.stream().filter(e -> {
                    String type = e.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
                    Boolean returnInChart = e.getBoolean(MetaDataConstant.PROPERTY_RETURN_IN_CHART);
                    return (MetaDataConstant.METADATA_DATATYPE_INT.equals(type) || MetaDataConstant.METADATA_DATATYPE_FLOAT.equals(type)) && (returnInChart != null && returnInChart);
                }).map(e -> e.getString(MetaDataConstant.MODEL_METRIC)).collect(Collectors.toSet());
                if (metrics.size() == 0) return new HashMap<>();
                else queryBuilder.must(QueryBuilders.termsQuery("metric", metrics));
            } else {
                if (CollUtil.isNotEmpty(resVo.getSigns())) {
                    metrics = new HashSet<>(resVo.getSigns());
                    queryBuilder.must(QueryBuilders.termsQuery("metric", metrics));
                }
            }
            long count = esUtil.count(esIndex, queryBuilder);
            searchSourceBuilder.from(0);
            searchSourceBuilder.size(count > DEFAULT_MAX_RESULT_WINDOW ? DEFAULT_MAX_RESULT_WINDOW : (int) count);
            //设置query 查询条件
            SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
            //根据设备编号进行分组  {"devNo":[]}
            Map<String, List<SearchHit>> groupMap = Arrays.stream(response.getInternalResponse().hits().getHits()).collect(Collectors.groupingBy(e -> {
                Map<String, Object> sourceAsMap = e.getSourceAsMap();
                return (String) sourceAsMap.get("deviceNo");
            }));
            for (Map.Entry<String, List<SearchHit>> entry : groupMap.entrySet()) {
                // {"devNo":{"timestamp":{"sign":"value"}}}
                Map<Long, JSONObject> temRes = new TreeMap<>();
                for (SearchHit hit : entry.getValue()) {
                    Map<String, Object> sourceAsMap = hit.getSourceAsMap();
                    Long key = (Long) sourceAsMap.get(TIME_FIELD);
                    JSONObject currentMetric = properties.get(sourceAsMap.get("metric").toString());
                    if (currentMetric != null) {
                        temRes.putIfAbsent(key, new JSONObject());
                        temRes.get(key).put(currentMetric.getString(MetaDataConstant.MODEL_NAME), sourceAsMap.getOrDefault("numValue", sourceAsMap.get("value")));
                    }
                }
                List<JSONObject> list = new ArrayList<>();
                //为中山水务写死的一个计算属性值
                for (Map.Entry<Long, JSONObject> entry2 : temRes.entrySet()) {
                    Instant instant = Instant.ofEpochMilli(entry2.getKey());
                    LocalDateTime time = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
                    JSONObject value = entry2.getValue();
                    value.put(HisDataStorageEngine.TIME_FIELD, time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                    XiotDevDeviceDto dto = resVo.getDtoMap().get(entry.getKey());
                    if (value.getFloat(ZSConstant.SSYW) != null) {
                        Float yw = value.getFloat(ZSConstant.SSYW);
                        if (dto.getY0000z() != null) {
                            value.put(ZSConstant.ZJGC, yw + dto.getY0000z());
                        }
                        if (dto.getY0000h() != null) {
                            value.put(ZSConstant.HJGC, yw + dto.getY0000h());
                        }
                    }
                    list.add(entry2.getValue());
                }
                result.put(entry.getKey(), list);
            }
            return result;
        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            return getCommonResult(result, esIndex, searchSourceBuilder, queryBuilder);
        }
        throw new UnsupportedOperationException("其他存储策略 getHistoryDataForOneProd 暂未实现");
    }

    @Override
    public void exportHistory(DeviceHistoryShareResVo resVo, HttpServletResponse httpResponse) {
        validateParamForGetPropData(resVo);
        String tenantId = BizContext.getTenantIdAsString();
        List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, resVo.getProdNo());
        Map<String, JSONObject> properties = prodUtils.getModelPropMetricCache(modelProperties.stream());
        String esIndex = getPropMetric(tenantId, resVo.getProdNo()) + "*";
        Long start = resVo.getStart().toEpochSecond(ZoneOffset.of("+8")) * 1000L;
        Long end = resVo.getEnd().toEpochSecond(ZoneOffset.of("+8")) * 1000L;
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        searchSourceBuilder.trackTotalHits(true);
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termsQuery("deviceNo", resVo.getDevNos()));
        queryBuilder.filter(QueryBuilders.rangeQuery(TIME_FIELD).lt(end).gte(start));
        searchSourceBuilder.sort(TIME_FIELD, SortOrder.ASC);
        searchSourceBuilder.query(queryBuilder);
        String storagePolicy = prodUtils.getStoragePolicy(tenantId, resVo.getProdNo());
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            Set<String> metrics;
            if (CollUtil.isNotEmpty(resVo.getSigns())) {
                metrics = new HashSet<>(resVo.getSigns());
                queryBuilder.must(QueryBuilders.termsQuery("metric", metrics));
            }
            long count = esUtil.count(esIndex, queryBuilder);
            //默认最大数量以内走普通数据导出
            if (count <= DEFAULT_MAX_RESULT_WINDOW) {
                searchSourceBuilder.from(0);
                searchSourceBuilder.size((int) count);
                //设置query 查询条件
                SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
                //<时间,<设备编码，数据JSONObejct>>
                Map<String, Map<String, JSONObject>> ttttmap = convertSearchHitToMap(resVo, properties, response.getHits().getHits());
                Map<String, List<JSONObject>> propertiesMap = new HashMap<>();
                propertiesMap.put(resVo.getProdNo(), modelProperties);
                HistoryEnum historyEnum = HistoryEnum.getByType(resVo.getType());
                File file = exportPropData(ttttmap, resVo.getDtoMap(), propertiesMap, new DeviceUtils.ExportDto(resVo.getStart().toLocalDate(), resVo.getEnd().toLocalDate(), historyEnum));
                try {
                    DeviceUtils.setOutputStream(httpResponse, Files.newInputStream(file.toPath()), historyEnum.getTitle() + ".xlsx");
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            } else {
                //超过默认最大数量的走 scroll API 导出
                // 使用scroll会导致行割裂和列割裂，即不能在一次scroll中返回所有设备和相同时间点的所有设备的列数据，所以使用scroll导出时，不同设备放入不同的sheet中
                DateTimeFormatter pattern2 = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                String time = resVo.getStart().format(pattern2) + "~" + resVo.getEnd().minusDays(1).format(pattern2);
                String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss");
                File file = FileUtil.file(System.getProperty("user.dir") + File.separator + "exportProp" + File.separator + format + BizContext.getUserId() + "exportProp.xlsx");
                HistoryEnum historyEnum = HistoryEnum.getByType(resVo.getType());
                List<String> scrollList = new ArrayList<>();
                ExcelWriter writer = ExcelUtil.getWriter(file);
                for (String deviceNo : resVo.getDevNos()) {
                    writer.setSheet("device_" + deviceNo);
                    writer.setColumnWidth(1, 18);
                    List<QueryBuilder> mustBuilders = queryBuilder.must();
                    //把 terms 的条件删除
                    if (mustBuilders.size() > 0) mustBuilders.remove(0);
                    mustBuilders.add(QueryBuilders.termQuery("deviceNo", deviceNo));
                    searchSourceBuilder.size(10000);
                    final Scroll scroll = new Scroll(TimeValue.timeValueMinutes(1L));
                    SearchResponse searchResponse = esUtil.search(esIndex, searchSourceBuilder, scroll);
                    String scrollId = searchResponse.getScrollId();
                    SearchHit[] searchHits = searchResponse.getHits().getHits();
                    Map<String, Integer> indexMap = new HashMap<>();
                    Integer atomicY = 7;
                    XiotDevDeviceDto deviceDto = resVo.getDtoMap().get(deviceNo);
                    writer.merge(3, 3, 0, 1, "点位名称", false);
                    writer.merge(4, 4, 0, 1, "设备编号", false);
                    writer.merge(5, 5, 0, 1, "设备类型", false);
                    writer.writeCellValue(0, 6, "序号");
                    writer.writeCellValue(1, 6, "采样时间");
                    Map<String, JSONObject> ttmap = getTTMap(deviceDto, properties, searchHits);
                    int j = 2;
                    for (Map.Entry<String, JSONObject> entry : ttmap.entrySet()) {
                        int gh = 0;
                        for (Map.Entry<String, Object> objectEntry : entry.getValue().entrySet()) {
                            if (objectEntry.getKey().equals(HisDataStorageEngine.TIME_FIELD)) continue;
                            String unit = null;
                            for (JSONObject property : modelProperties) {
                                if (property.getString(MetaDataConstant.MODEL_NAME).equals(objectEntry.getKey())) {
                                    unit = property.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT);
                                    break;
                                }
                            }
                            if (unit != null) unit = "(" + unit + ")";
                            //写入属性名称+单位
                            writer.writeCellValue(j, 6, objectEntry.getKey() + (unit == null ? "" : unit));
                            indexMap.put(objectEntry.getKey(), j);
                            gh++;
                            //自动伸缩单元格宽度
                            writer.setColumnWidth(j, writer.getSheet().getColumnWidth(j++) * 19 / (10 * 256));
                        }
                        int starRow = j - gh, endRow = j - 1;
                        if (starRow < endRow) {
                            writer.merge(3, 3, j - gh, j - 1, deviceDto.getPosName(), true);
                            writer.merge(4, 4, j - gh, j - 1, deviceDto.getDevNo(), false);
                            writer.merge(5, 5, j - gh, j - 1, deviceDto.getProdInfo().getProdName(), false);
                        } else {
                            writer.writeCellValue(starRow, 3, deviceDto.getPosName());
                            writer.writeCellValue(starRow, 4, deviceDto.getDevNo());
                            writer.writeCellValue(starRow, 5, deviceDto.getProdInfo().getProdName());
                        }
                        break; // NOSONAR
                    }
                    while (searchHits.length > 0) {
                        exportPropDataFroScroll(writer, ttmap, atomicY, indexMap);
                        SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                        scrollRequest.scroll(scroll);
                        searchResponse = esUtil.scroll(scrollRequest);
                        scrollId = searchResponse.getScrollId();
                        searchHits = searchResponse.getHits().getHits();
                        ttmap = getTTMap(deviceDto, properties, searchHits);
                    }
                    scrollList.add(scrollId);
                    writer.merge(0, 0, 0, j - 1, historyEnum.getTitle(), false);
                    writer.merge(1, 1, 0, j - 1, time, false);
                    writer.merge(2, 2, 0, j - 1, "制表时间：" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy年MM月dd日")), false);
                }
                writer.close();
                //清除游标滚屏
                ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
                clearScrollRequest.setScrollIds(scrollList);
                try {
                    esUtil.clearScroll(clearScrollRequest);
                    DeviceUtils.setOutputStream(httpResponse, Files.newInputStream(file.toPath()), historyEnum.getTitle() + ".xlsx");
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            throw new UnsupportedOperationException("列式存储策略 数据导出 暂未实现");
        }
    }

    private void validateParamForGetPropData(DeviceHistoryShareResVo resVo) {
        LocalDateTime threeMonthsAgo = resVo.getEnd().minus(Period.ofMonths(3));
        if (resVo.getStart().isBefore(threeMonthsAgo)) {
            throw new IllegalArgumentException("时间跨度不得超过三个月");
        }
        if (resVo.getDevNos().size() > 10) throw new IllegalArgumentException("同时查询设备数量不得超过10个");
    }

    public void exportPropDataFroScroll(ExcelWriter writer, Map<String, JSONObject> ttmap, Integer atomicY, Map<String, Integer> indexMap) {
        int x = 1;
        int tempy = atomicY - 7;
        for (Map.Entry<String, JSONObject> entry : ttmap.entrySet()) {
            //写入序号
            writer.writeCellValue(0, atomicY, x + tempy);
            //写入采样时间
            writer.writeCellValue(1, atomicY, entry.getKey());
            for (Map.Entry<String, Object> tttt : entry.getValue().entrySet()) {
                if (tttt.getKey().equals(HisDataStorageEngine.TIME_FIELD)) continue;
                //写入采集值
                Integer column = indexMap.get(tttt.getKey());
                if (column != null) {
                    writer.writeCellValue(column, atomicY, tttt.getValue());
                }
            }
            x++;
            atomicY++;
        }
    }


    public File exportPropData(Map<String, Map<String, JSONObject>> ttttmap, Map<String, XiotDevDeviceDto> dtoMap, Map<String, List<JSONObject>> propertiesMap, DeviceUtils.ExportDto resVo) {
        DateTimeFormatter pattern2 = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String time = resVo.getStart().format(pattern2) + "~" + resVo.getEnd().minusDays(1).format(pattern2);
        String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss");
        File file = FileUtil.file(System.getProperty("user.dir") + File.separator + "exportProp" + File.separator + format + BizContext.getUserId() + "exportProp.xlsx");
        ExcelWriter writer = ExcelUtil.getWriter(file);
        writer.merge(3, 3, 0, 1, "点位名称", false);
        writer.merge(4, 4, 0, 1, "设备编号", false);
        writer.merge(5, 5, 0, 1, "设备类型", false);
        writer.writeCellValue(0, 6, "序号");
        writer.writeCellValue(1, 6, "采样时间");
        writer.setColumnWidth(1, 18);
        // <<设备编码,sign名称>,所在列编号>
        Map<Tuple2<String, String>, Integer> indexMap = new HashMap<>();
        int j = 2;
        for (Map.Entry<String, Map<String, JSONObject>> entry : ttttmap.entrySet()) {
            Map<String, JSONObject> valueMap = entry.getValue();
            for (Map.Entry<String, JSONObject> valueEntry : valueMap.entrySet()) {
                JSONObject tttt = valueEntry.getValue();
                int gh = 0;
                XiotDevDeviceDto device = dtoMap.get(valueEntry.getKey());
                for (Map.Entry<String, Object> objectEntry : tttt.entrySet()) {
                    if (objectEntry.getKey().equals(HisDataStorageEngine.TIME_FIELD)) continue;
                    List<JSONObject> properties = propertiesMap.get(device.getProdInfo().getProdNo());
                    String unit = null;
                    for (JSONObject property : properties) {
                        if (property.getString(MetaDataConstant.MODEL_NAME).equals(objectEntry.getKey())) {
                            unit = property.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT);
                            break;
                        }
                    }
                    if (unit != null) unit = "(" + unit + ")";
                    //写入属性名称+单位
                    writer.writeCellValue(j, 6, objectEntry.getKey() + (unit == null ? "" : unit));
                    writer.autoSizeColumn(j);
                    indexMap.put(Tuples.of(valueEntry.getKey(), objectEntry.getKey()), j);
                    gh++;
                    //自动伸缩单元格宽度
                    writer.setColumnWidth(j, writer.getSheet().getColumnWidth(j++) * 19 / (10 * 256));
                }
                int starRow = j - gh, endRow = j - 1;
                if (starRow < endRow) {
                    writer.merge(3, 3, j - gh, j - 1, device.getPosName(), true);
                    writer.merge(4, 4, j - gh, j - 1, device.getDevNo(), false);
                    writer.merge(5, 5, j - gh, j - 1, device.getProdInfo().getProdName(), false);
                } else {
                    writer.writeCellValue(starRow, 3, device.getPosName());
                    writer.writeCellValue(starRow, 4, device.getDevNo());
                    writer.writeCellValue(starRow, 5, device.getProdInfo().getProdName());
                }
            }
            break; // NOSONAR
        }
        writer.merge(0, 0, 0, j - 1, resVo.getHistoryEnum().getTitle(), false);
        writer.merge(1, 1, 0, j - 1, time, false);
        writer.merge(2, 2, 0, j - 1, "制表时间：" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy年MM月dd日")), false);
        int x = 1, y = 7;
        for (Map.Entry<String, Map<String, JSONObject>> entry : ttttmap.entrySet()) {
            //写入序号
            writer.writeCellValue(0, y, x);
            //写入采样时间
            writer.writeCellValue(1, y, entry.getKey());
            for (Map.Entry<String, JSONObject> valueEntry : entry.getValue().entrySet()) {
                for (Map.Entry<String, Object> tttt : valueEntry.getValue().entrySet()) {
                    if (tttt.getKey().equals(HisDataStorageEngine.TIME_FIELD)) continue;
                    //写入采集值
                    Integer column = indexMap.get(Tuples.of(valueEntry.getKey(), tttt.getKey()));
                    if (column != null) {
                        writer.writeCellValue(column, y, tttt.getValue());
                    }
                }
            }
            x++;
            y++;
        }
        // 关闭writer，释放内存
        writer.close();
        return file;
    }

    @Override
    public Map<String, List<JSONObject>> getHistoryAvgDataForOneProd(DeviceHistoryShareResVo resVo) {
        String tenantId = BizContext.getTenantIdAsString();
        String esIndex = getPropMetric(tenantId, resVo.getProdNo()) + "*";
        String storagePolicy = prodUtils.getStoragePolicy(tenantId, resVo.getProdNo());
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termsQuery("deviceNo", resVo.getDevNos()));
            List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, resVo.getProdNo());
            Map<String, JSONObject> properties = prodUtils.getModelPropMetricCache(modelProperties.stream());
            Set<String> metrics = modelProperties.stream().filter(e -> {
                String type = e.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE);
                Boolean returnInChart = e.getBoolean(MetaDataConstant.PROPERTY_RETURN_IN_CHART);
                return (MetaDataConstant.METADATA_DATATYPE_INT.equals(type) || MetaDataConstant.METADATA_DATATYPE_FLOAT.equals(type)) && (returnInChart != null && returnInChart);
            }).map(e -> e.getString(MetaDataConstant.MODEL_METRIC)).collect(Collectors.toSet());
            if (metrics.size() == 0) return new HashMap<>();
            else queryBuilder.must(QueryBuilders.termsQuery("metric", metrics));
            Long start = resVo.getStart().toEpochSecond(ZoneOffset.of("+8")) * 1000L;
            Long end = resVo.getEnd().toEpochSecond(ZoneOffset.of("+8")) * 1000L;
            queryBuilder.filter(QueryBuilders.rangeQuery(TIME_FIELD).lt(end).gte(start));
            //设置过滤条件
            searchSourceBuilder.query(queryBuilder);
            //不需要原始数据
            searchSourceBuilder.size(0);
            String groupByDeviceNo = "group_by_deviceNo", groupByTimestamp = "group_by_timestamp", groupByMetric = "group_by_metric", numValueAverage = "numValue_average";
            HistoryEnum historyEnum = HistoryEnum.getByType(resVo.getType());
            DateHistogramAggregationBuilder timestampAggBuilder = AggregationBuilders.dateHistogram(groupByTimestamp).field(TIME_FIELD).format(historyEnum.getFormat());
            //按月分组需要使用 calendar_interval
            if ("year".equals(resVo.getType())) {
                timestampAggBuilder.calendarInterval(historyEnum.getInterval());
            } else {
                //其他的使用 fixed_inteval
                timestampAggBuilder.fixedInterval(historyEnum.getInterval());
            }
            timestampAggBuilder.subAggregation(AggregationBuilders.terms(groupByMetric).field("metric").size(10).subAggregation(AggregationBuilders.avg(numValueAverage).field("numValue")));
            searchSourceBuilder.aggregation(AggregationBuilders.terms(groupByDeviceNo).field("deviceNo").size(1000).subAggregation(timestampAggBuilder));
            SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
            Aggregations aggregations = response.getAggregations();
            Map<String, List<JSONObject>> result = new HashMap<>();
            for (Terms.Bucket groupByDevNoBucket : ((ParsedStringTerms) aggregations.get(groupByDeviceNo)).getBuckets()) {
                String deviceNo = groupByDevNoBucket.getKeyAsString();
                List<JSONObject> value = new ArrayList<>();
                for (Histogram.Bucket groupByTimestampBucket : ((ParsedDateHistogram) groupByDevNoBucket.getAggregations().get(groupByTimestamp)).getBuckets()) {
                    String timestamp = ((ZonedDateTime) groupByTimestampBucket.getKey()).plusHours(8).format(DateTimeFormatter.ofPattern(historyEnum.getFormat()));
                    JSONObject jsonObject = new JSONObject();
                    jsonObject.put(HisDataStorageEngine.TIME_FIELD, timestamp);
                    for (Terms.Bucket groupByMetricBucket : ((ParsedStringTerms) groupByTimestampBucket.getAggregations().get(groupByMetric)).getBuckets()) {
                        String sign = groupByMetricBucket.getKeyAsString();
                        ParsedAvg valueAverage = groupByMetricBucket.getAggregations().get(numValueAverage);
                        if (!"Infinity".equals(valueAverage.getValueAsString())) {
                            jsonObject.put(properties.get(sign).getString(MetaDataConstant.MODEL_NAME), valueAverage.getValue());
                        }
                        if (ZSConstant.SSYW_SIGN.equals(sign)) {
                            XiotDevDeviceDto dto = resVo.getDtoMap().get(deviceNo);
                            double yw = valueAverage.getValue();
                            if (dto.getY0000z() != null) {
                                jsonObject.put(ZSConstant.ZJGC, yw + dto.getY0000z());
                            }
                            if (dto.getY0000h() != null) {
                                jsonObject.put(ZSConstant.HJGC, yw + dto.getY0000h());
                            }
                        }
                    }
                    if (jsonObject.size() > 1) value.add(jsonObject);
                }
                result.put(deviceNo, value);
            }
            return result;
        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            throw new UnsupportedOperationException("列式存储策略 获取聚合平均值 暂未实现");
        }
        throw new UnsupportedOperationException("其他存储策略 获取聚合平均值 暂未实现");
    }


    @Override
    public List<JSONObject> getHistoryDataForDataShow(DeviceHistoryShareResVo resVo) {
        List<JSONObject> result = new ArrayList<>();
        Map<String, List<JSONObject>> listMap = getHistoryDataForOneProd(resVo, false);
        for (Map.Entry<String, List<JSONObject>> listEntry : listMap.entrySet()) {
            XiotDevDeviceDto deviceDto = resVo.getDtoMap().get(listEntry.getKey());
            for (JSONObject vee : listEntry.getValue()) {
                String collectTime = "采集时间";
                if (vee.getString(vee.getString(collectTime)) != null) {
                    SimpleDateFormat oldFormat = new SimpleDateFormat("yyyyMMddHHmmss");
                    SimpleDateFormat newFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    Date date;
                    try {
                        date = oldFormat.parse(vee.getString(collectTime));
                    } catch (ParseException e) {
                        log.error("数据查看采集时间格式转换错误");
                        throw new RuntimeException(e);
                    }
                    vee.put(collectTime, newFormat.format(date));
                }
                vee.put("设备名称", deviceDto.getDevName());
                vee.put("设备编码", deviceDto.getDevNo());
                result.add(vee);
            }
        }
        return result;
    }

    @Override
    public Map<String, List<JSONObject>> getEventHistoryData(EventHistoryReqVo reqVo) {
        LocalDateTime threeMonthsAgo = reqVo.getEndTime().minus(Period.ofMonths(3));
        LocalDateTime oneYearAgo = reqVo.getEndTime().minus(Period.ofYears(1));
        if (reqVo.getStartTime().isBefore(threeMonthsAgo) && !reqVo.isOneYear()) {
            throw new IllegalArgumentException("时间跨度不得超过三个月");
        } else if (reqVo.isOneYear() && reqVo.getStartTime().isBefore(oneYearAgo)) {
            throw new IllegalArgumentException("时间跨度不得超过一年");
        }
        Map<String, List<JSONObject>> result = new HashMap<>();
        String storagePolicy = prodUtils.getStoragePolicy(BizContext.getTenantIdAsString(), reqVo.getProdNo());
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            throw new UnsupportedOperationException("行式存储 事件历史数据查询 暂未实现");
        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            String esIndex = getEsEventIndex(BizContext.getTenantIdAsString(), reqVo.getProdNo(), reqVo.getEventId());
            Long start = reqVo.getStartTime().toEpochSecond(ZoneOffset.of("+8")) * 1000L;
            Long end = reqVo.getEndTime().toEpochSecond(ZoneOffset.of("+8")) * 1000L;
            SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
            searchSourceBuilder.trackTotalHits(true);
            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termsQuery("deviceNo", reqVo.getDevNos()));
            queryBuilder.filter(QueryBuilders.rangeQuery(TIME_FIELD).lt(end).gte(start));
            searchSourceBuilder.sort(TIME_FIELD, SortOrder.DESC);
            searchSourceBuilder.query(queryBuilder);
            return getCommonResult(result, esIndex, searchSourceBuilder, queryBuilder);
        }
        throw new UnsupportedOperationException("其他存储策略 获取事件历史数据 暂未实现");
    }

    private Map<String, List<JSONObject>> getCommonResult(Map<String, List<JSONObject>> result, String esIndex, SearchSourceBuilder searchSourceBuilder, BoolQueryBuilder queryBuilder) {
        long count = esUtil.count(esIndex, queryBuilder);
        searchSourceBuilder.from(0);
        searchSourceBuilder.size(count > DEFAULT_MAX_RESULT_WINDOW ? DEFAULT_MAX_RESULT_WINDOW : (int) count);
        //设置query 查询条件
        SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
        //根据设备编号进行分组  {"devNo":[]}
        Map<String, List<SearchHit>> groupMap = Arrays.stream(response.getInternalResponse().hits().getHits()).collect(Collectors.groupingBy(e -> {
            Map<String, Object> sourceAsMap = e.getSourceAsMap();
            return (String) sourceAsMap.get("deviceNo");
        }));
        for (Map.Entry<String, List<SearchHit>> entry : groupMap.entrySet()) {
            String devNo = entry.getKey();
            List<JSONObject> resultVal = new ArrayList<>();
            for (SearchHit hit : entry.getValue()) {
                Map<String, Object> sourceAsMap = hit.getSourceAsMap();
                resultVal.add(new JSONObject(sourceAsMap));
            }
            result.put(devNo, resultVal);
        }
        return result;
    }

    @Override
    public Map<String, List<JSONObject>> getEventHistoryDataByQueryDto(EventHistoryReqVo reqVo) {
        Map<String, List<JSONObject>> result = new HashMap<>();
        String storagePolicy = prodUtils.getStoragePolicy(BizContext.getTenantIdAsString(), reqVo.getProdNo());
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termsQuery("deviceNo", reqVo.getDevNos()));
        for (Map.Entry<String, Object> queryDto : reqVo.getQueryDtos().entrySet()) {
            queryBuilder.must(QueryBuilders.termQuery(queryDto.getKey(), queryDto.getValue()));
        }
        searchSourceBuilder.sort(TIME_FIELD, SortOrder.DESC);
        searchSourceBuilder.query(queryBuilder);
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            throw new UnsupportedOperationException("行式存储 根据字段获取事件历史数据 暂未实现");

        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            String esIndex = getEsEventIndex(BizContext.getTenantIdAsString(), reqVo.getProdNo(), reqVo.getEventId());
            return getCommonResult(result, esIndex, searchSourceBuilder, queryBuilder);

        }
        throw new UnsupportedOperationException("其他存储策略 根据字段获取事件历史数据 暂未实现");
    }

    @Override
    public Map<String, JSONObject> getEventLatestData(EventHistoryReqVo reqVo) {
        Map<String, JSONObject> result = new HashMap<>();
        String storagePolicy = prodUtils.getStoragePolicy(BizContext.getTenantIdAsString(), reqVo.getProdNo());
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            throw new UnsupportedOperationException("行式存储 获取事件最新数据 暂未实现");
        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            String esIndex = getEsEventIndex(BizContext.getTenantIdAsString(), reqVo.getProdNo(), reqVo.getEventId());
            SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termsQuery("deviceNo", reqVo.getDevNos()));
            searchSourceBuilder.sort(TIME_FIELD, SortOrder.DESC);
            searchSourceBuilder.query(queryBuilder);
            searchSourceBuilder.from(0);
            searchSourceBuilder.size(1);
            //设置query 查询条件
            SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
            //根据设备编号进行分组  {"devNo":[]}
            Map<String, List<SearchHit>> groupMap = Arrays.stream(response.getInternalResponse().hits().getHits()).collect(Collectors.groupingBy(e -> {
                Map<String, Object> sourceAsMap = e.getSourceAsMap();
                return (String) sourceAsMap.get("deviceNo");
            }));
            for (Map.Entry<String, List<SearchHit>> entry : groupMap.entrySet()) {
                String devNo = entry.getKey();
                for (SearchHit hit : entry.getValue()) {
                    Map<String, Object> sourceAsMap = hit.getSourceAsMap();
                    result.put(devNo, new JSONObject(sourceAsMap));
                    break; // NOSONAR
                }
            }
            return result;
        }
        throw new UnsupportedOperationException("其他存储策略 获取事件最新数据 暂未实现");

    }

    @Override
    public List<MapDevModelDataRespVo> getDevDataForMap(String tenantId, String prodNo, String devNo, List<String> signList) {
        String storagePolicy = prodUtils.getStoragePolicy(BizContext.getTenantIdAsString(), prodNo);
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            String esIndex = getPropMetric(tenantId, prodNo) + "*";
            SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
            searchSourceBuilder.trackTotalHits(true);
            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termQuery("deviceNo", devNo)).minimumShouldMatch("1");
            //设置query 查询条件
            searchSourceBuilder.query(queryBuilder);
            List<QueryBuilder> shouldBuilder = queryBuilder.should();
            //加入metric过滤
            for (String metric : signList) {
                shouldBuilder.add(QueryBuilders.termQuery("metric", metric));
            }
            String groupByTimestamp = "group_by_timestamp", sourceData = "source_data";
            TermsAggregationBuilder aggregation = AggregationBuilders.terms(groupByTimestamp).field(TIME_FIELD).size(2).order(BucketOrder.key(false)).subAggregation(AggregationBuilders.topHits(sourceData).size(signList.size()).sort(SortBuilders.fieldSort(TIME_FIELD).order(SortOrder.DESC)));

            //设置分组查询条件
            searchSourceBuilder.aggregation(aggregation);
            //普通查询的数据不关注，size=0
            searchSourceBuilder.size(0);
            SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
            List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, prodNo);
            //属性 list转map加快查找
            Map<String, JSONObject> propMap = prodUtils.getModelPropMetricCache(modelProperties.stream());
            List<MapDevModelDataRespVo> result = new ArrayList<>();
            List<? extends Terms.Bucket> groupByTimeBuckets = ((ParsedLongTerms) response.getAggregations().get(groupByTimestamp)).getBuckets();
            Map<String, Object> secondMap = new HashMap<>();
            if (groupByTimeBuckets.size() > 1) {
                Long timestamp2 = Long.parseLong(groupByTimeBuckets.get(1).getKey().toString());
                secondMap.put(TIME_FIELD, timestamp2);
                for (SearchHit topHits : ((ParsedTopHits) groupByTimeBuckets.get(1).getAggregations().get(sourceData)).getHits()) {
                    Map<String, Object> valueMap = topHits.getSourceAsMap();
                    secondMap.put(valueMap.get("metric").toString(), valueMap.get("value"));
                }
            }
            if (groupByTimeBuckets.size() > 0) {
                Long timestamp1 = Long.parseLong(groupByTimeBuckets.get(0).getKey().toString());
                for (SearchHit topHits : ((ParsedTopHits) groupByTimeBuckets.get(0).getAggregations().get(sourceData)).getHits()) {
                    Map<String, Object> valueMap = topHits.getSourceAsMap();
                    String metric = valueMap.get("metric").toString();
                    JSONObject currentSign = propMap.get(metric);
                    MapDevModelDataRespVo respVo = new MapDevModelDataRespVo();
                    respVo.setMetric(metric);
                    respVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
                    respVo.setItemName(currentSign.getString(MetaDataConstant.MODEL_NAME));
                    respVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
                    respVo.setTimestamp1(timestamp1);
                    respVo.setValue1(valueMap.get("value"));
                    if (secondMap.size() > 0) {
                        respVo.setTimestamp2((Long) secondMap.get(TIME_FIELD));
                        respVo.setValue2(secondMap.get(metric));
                    }
                    //时间类型进行格式化
                    if (MetaDataConstant.METADATA_DATATYPE_TIME.equals(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE))) {
                        String format = currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString("format");
                        DateTimeFormatter oldFor = DateTimeFormatter.ofPattern(format);
                        DateTimeFormatter newFor = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                        try {
                            respVo.setValue1(LocalDateTime.parse(respVo.getValue1().toString(), oldFor).format(newFor));
                        } catch (Exception e) {
                            log.error("devNo:{}时间类型转换异常",devNo);
                            log.error(e.getMessage(),e);
                            respVo.setValue1(getNearestTime());
                        }
                        if (groupByTimeBuckets.size() > 1) {
                            respVo.setValue2(LocalDateTime.parse(respVo.getValue2().toString(), oldFor).format(newFor));
                        }
                    }
                    //枚举类型展示进行调整
                    else if (MetaDataConstant.METADATA_DATATYPE_ENUM.equals(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE))) {
                        JSONObject specs = currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS);
                        if (specs.containsKey(respVo.getValue1().toString())) {
                            respVo.setValue1(specs.get(respVo.getValue1().toString()));
                            if (respVo.getValue2() != null && specs.containsKey(respVo.getValue2().toString())) {
                                respVo.setValue2(specs.get(respVo.getValue2().toString()));
                            }
                        } else log.warn("产品{}的物模型属性{}对应的枚举值{}未定义", prodNo, metric, respVo.getValue1());
                    }
                    result.add(respVo);
                }
            }
            return result;
        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            String esIndex = getPropMetric(tenantId, prodNo) + "*";
            List<MapDevModelDataRespVo> dataResp = new ArrayList<>();
            for (String metric : signList) {
                SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
                searchSourceBuilder.trackTotalHits(true);
                BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery().must(QueryBuilders.termQuery("deviceNo", devNo));
                //设置query 查询条件
                searchSourceBuilder.query(queryBuilder);
                queryBuilder.must(QueryBuilders.existsQuery(metric));
                searchSourceBuilder.size(2);
                SearchResponse response = esUtil.search(esIndex, searchSourceBuilder);
                if (response == null) return Collections.emptyList();
                List<JSONObject> modelProperties = prodUtils.getModelProperties(tenantId, prodNo);
                //属性 list转map加快查找
                Map<String, JSONObject> propMap = prodUtils.getModelPropMetricCache(modelProperties.stream());
                SearchHit[] hits = response.getHits().getHits();
                JSONObject currentSign = propMap.get(metric);
                MapDevModelDataRespVo dataRespVo = new MapDevModelDataRespVo();
                dataRespVo.setType(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getString(MetaDataConstant.MODEL_TYPE));
                dataRespVo.setItemName(currentSign.getString(MetaDataConstant.MODEL_NAME));
                dataRespVo.setMetric(metric);
                Map<String, Object> firstMap = hits[0].getSourceAsMap();
                dataRespVo.setValue1(firstMap.get(metric));
                dataRespVo.setTimestamp1(((Long) firstMap.get(TIME_FIELD)));
                Map<String, Object> secondMap = hits[1].getSourceAsMap();
                dataRespVo.setValue2(secondMap.get(metric));
                dataRespVo.setTimestamp2((Long) secondMap.get(TIME_FIELD));
                dataRespVo.setUnit(currentSign.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT));
                dataResp.add(dataRespVo);
            }
            return dataResp;
        }
        throw new UnsupportedOperationException("其他存储策略 获取属性数据（首页地图） 暂未实现");
    }


    @Override
    public XiotDevProdModuleDataVo getModelDetail(XiotAdminDeviceModelDataDto dto) throws IOException {
        String tenantId = BizContext.getTenantIdAsString();
        String tableName = getPropMetric(tenantId, dto.getProdNo());
        JSONObject requestBody = new JSONObject();
        int time;
        if ("2".equals(dto.getType())) {
            time = 1;
        } else if ("3".equals(dto.getType())) {
            time = 3;
        } else if ("4".equals(dto.getType())) {
            time = 7;
        } else {
            log.warn("时间类型传入错误");
            throw new IllegalArgumentException("时间类型传入错误请检查");
        }
        String storagePolicy = prodUtils.getStoragePolicy(tenantId, dto.getProdNo());
        if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) {
            requestBody.put("query", "SELECT timestamp,value  FROM  \"" + tableName + "*\" where metric = ? and timestamp > now()-INTERVAL ? days order by timestamp desc");
            requestBody.put("params", new Object[]{dto.getMetric(), time});
        } else if (storagePolicy.equals(DeviceConstant.COLUMN_STORE_POLICY)) {
            String sql = CharSequenceUtil.format("SELECT timestamp,{}  FROM  \"" + tableName + "*\" where {} is not null and timestamp > now()-INTERVAL {} days order by timestamp desc", dto.getMetric(), dto.getMetric(), time);
            requestBody.put("query", sql);
        } else throw new UnsupportedOperationException("其他存储策略暂未实现");
        List<Map<String, Object>> mapList = null;
        try {
            mapList = esUtil.sqlSearch("POST", requestBody.toJSONString());
        } catch (IOException e) {
            log.error(e.getMessage());
            if (e instanceof ResponseException) {
                ResponseException responseException = (ResponseException) e;
                String responseBody = EntityUtils.toString(responseException.getResponse().getEntity());
                JSONObject result = JSONObject.parseObject(responseBody);
                if ("verification_exception".equals(result.getJSONObject("error").getString("type"))) {
                    throw new IllegalArgumentException("查找的上报属性不存在请检查");
                }
            }
        }
        if (mapList == null) return new XiotDevProdModuleDataVo();
        List<Map<String, Object>> dps = mapList.stream().map(e -> {
            if (storagePolicy.equals(DeviceConstant.ROW_STORE_POLICY)) return new HashMap<String, Object>() {{ // NOSONAR
                put("time", e.get(TIME_FIELD)); // NOSONAR
                put("value", e.get("value")); // NOSONAR
            }}; // NOSONAR
            else return new HashMap<String, Object>() {{ // NOSONAR
                put("time", e.get(TIME_FIELD)); // NOSONAR
                put("value", e.get(dto.getMetric())); // NOSONAR
            }}; // NOSONAR
        }).collect(Collectors.toList());
        Collections.reverse(dps);
        XiotDevProdModuleDataVo dataVo = new XiotDevProdModuleDataVo();
        dataVo.setMetric(dto.getMetric());
        dataVo.setDps(dps);
        return dataVo;
    }

    /**
     * 创建index模板
     */
    @PostConstruct
    public void initialize() {
        this.bulkProcessor = esUtil.createBulkProcessor();
        //创建年月日的index时间pipeline
        createDynamicDateProcessor();
        //预先创建之后的属性和事件index
        scheduledCreateEsIndex();
    }

    /**
     * 每周天凌晨的时候运行一次，创建下一周的index
     */
    @Scheduled(cron = "0 0 0 ? * SUN ")
    @SchedulerLock(name = "ElasticDataStorageEngine_scheduledCreateEsIndex", lockAtLeastFor = "PT5S")
    public void scheduledCreateEsIndex() {
        log.info("自动创建未来的index");
        createFutureIndex();
    }

    /**
     * 初始化和定时创建index
     */
    private void createFutureIndex() {
        for (XiotDevProdModelDto modelDto : prodModelMapper.getPage(Wrappers.<XiotDevProdModel>query().eq("prod.is_standard", DeviceConstant.IS_NOT_STANDARD).eq("prod.is_delete", DeviceConstant.NOT_DELETE))) {
            //自动创建属性 index
            JSONObject metaData = JSONObject.parseObject(modelDto.getProdModel());
            String storePolicy = metaData.getJSONObject(MetaDataConstant.METADATA_TYPE_PROFILES).getString(MetaDataConstant.MODEL_STORE_POLICY);
            String propIndex = getPropMetric(modelDto.getTenantId() + "", modelDto.getProdNo());
            //行式存储结构固定，不需要修改
            if (storePolicy == null || DeviceConstant.ROW_STORE_POLICY.equals(storePolicy)) {
                //创建属性index
                if (!esUtil.ifExists(propIndex)) {
                    getStoreStrategyIndex(propIndex, e -> esUtil.createIndex(e, esUtil.getPropMappingBuilder()));
                }
                //列式存储可根据物模型新增字段
            } else if (DeviceConstant.COLUMN_STORE_POLICY.equals(storePolicy)) {
                List<JSONObject> propColumns = metaData.getJSONArray(MetaDataConstant.METADATA_TYPE_PROPERTY).toJavaList(JSONObject.class);
                getStoreStrategyIndex(propIndex, e -> esUtil.createIndex(e, propColumns, true));
            }

            //自动创建事件index
            List<JSONObject> events = metaData.getJSONArray(MetaDataConstant.METADATA_TYPE_EVENT).toJavaList(JSONObject.class);
            events.forEach(e -> {
                String eventIndex = getEventMetric(modelDto.getTenantId() + "", modelDto.getProdNo(), e.getString(MetaDataConstant.MODEL_METRIC));
                List<JSONObject> eventColumns = e.getJSONArray(MetaDataConstant.MODEL_OUTPUT_DATA).toJavaList(JSONObject.class);
                //没有的话创建事件index
                getStoreStrategyIndex(eventIndex, t -> esUtil.createIndex(t, eventColumns, false));

            });

        }
    }


    /**
     * 创建基于指定时间字段自动生成索引名称的处理器
     */
    private void createDynamicDateProcessor() {
        String yearlySource = CharSequenceUtil.format("{\"description\":\"yearly xiot-device-date-time index naming\",\"processors\":[{\"date_index_name\":{\"field\":\"timestamp\",\"date_rounding\":\"d\",\"timezone\":\"GMT+8\",\"index_name_prefix\":\"{{{_index}}}_\",\"index_name_format\":\"{}\",\"date_formats\":[\"UNIX_MS\"]}}]}", ESStoreStrategyEnum.YEAR.getFormat());
        esUtil.createPipeLine(yearlySource, ESStoreStrategyEnum.YEAR.getPipelineName());
        String monthlySource = CharSequenceUtil.format("{\"description\":\"monthly xiot-device-date-time index naming\",\"processors\":[{\"date_index_name\":{\"field\":\"timestamp\",\"date_rounding\":\"d\",\"timezone\":\"GMT+8\",\"index_name_prefix\":\"{{{_index}}}_\",\"index_name_format\":\"{}\",\"date_formats\":[\"UNIX_MS\"]}}]}", ESStoreStrategyEnum.MONTH.getFormat());
        esUtil.createPipeLine(monthlySource, ESStoreStrategyEnum.MONTH.getPipelineName());
        String dailySource = CharSequenceUtil.format("{\"description\":\"daily xiot-device-date-time index naming\",\"processors\":[{\"date_index_name\":{\"field\":\"timestamp\",\"date_rounding\":\"d\",\"timezone\":\"GMT+8\",\"index_name_prefix\":\"{{{_index}}}_\",\"index_name_format\":\"{}\",\"date_formats\":[\"UNIX_MS\"]}}]}", ESStoreStrategyEnum.DAY.getFormat());
        esUtil.createPipeLine(dailySource, ESStoreStrategyEnum.DAY.getPipelineName());
    }

    public String getPipelineName() {
        String pipelineName = null;
        switch (storeStrategy) {
            case DAY:
                pipelineName = ESStoreStrategyEnum.DAY.getPipelineName();
                break;
            case MONTH:
                pipelineName = ESStoreStrategyEnum.MONTH.getPipelineName();
                break;
            case YEAR:
                pipelineName = ESStoreStrategyEnum.YEAR.getPipelineName();
                break;
            case NONE:
                break;
            default:
                throw new RuntimeException("es插入错误：错误的pipelineName");
        }
        return pipelineName;
    } // NOSONAR
    public static String getNearestTime() {
        LocalDateTime now = LocalDateTime.now();

        // 获取当前分钟数
        int minute = now.getMinute();
        int unitsPlace = minute % 10;
        int nearestMinute;

        // 根据分钟的个位数决定最近的整0分或5分
        if (unitsPlace < 5) {
            nearestMinute = (minute / 10) * 10; // 向下取整到0
        } else {
            nearestMinute = (minute / 10) * 10 + 5; // 向下取整到5
        }

        // 如果分钟超过60则调整
//        if (nearestMinute >= 60) {
//            now = now.plusHours(1).withMinute(0);
//        } else {
//            now = now.withMinute(nearestMinute);
//        }
        now = now.withMinute(nearestMinute);
        // 秒和纳秒设置为0
        now = now.withSecond(0).withNano(0);

        // 格式化输出
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return now.format(formatter);
    }
}
