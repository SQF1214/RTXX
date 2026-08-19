package com.goodyear.xiot.device.srv.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import lombok.Data;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.util.EntityUtils;
import org.elasticsearch.action.bulk.BackoffPolicy;
import org.elasticsearch.action.bulk.BulkProcessor;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.ingest.PutPipelineRequest;
import org.elasticsearch.action.search.*;
import org.elasticsearch.action.support.IndicesOptions;
import org.elasticsearch.action.support.master.AcknowledgedResponse;
import org.elasticsearch.client.*;
import org.elasticsearch.client.core.CountRequest;
import org.elasticsearch.client.indices.*;
import org.elasticsearch.cluster.metadata.MappingMetadata;
import org.elasticsearch.common.bytes.BytesArray;
import org.elasticsearch.common.settings.Settings;
import org.elasticsearch.common.unit.ByteSizeUnit;
import org.elasticsearch.common.unit.ByteSizeValue;
import org.elasticsearch.common.xcontent.XContentBuilder;
import org.elasticsearch.common.xcontent.XContentFactory;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.search.Scroll;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 〈功能概述〉<br>
 *
 * @className: ElasticSearchUtil
 * @package: com.goodyear.xiot.device.srv.store.hisdata.es
 * @author: fred
 * @date: 2021/12/27 8:04
 */
@Configuration
@ConfigurationProperties(prefix = "spring.elasticsearch.rest")
@Slf4j
@Data
public class ElasticSearchUtil {
    public final String TIME_FIELD = "timestamp";
    private final String MAPPING_PROPERTIES = "properties";
    private final Integer NUMBER_OF_REPLICAS = 1;
    private final RequestOptions requestOptions = RequestOptions.DEFAULT;
    private final RestClient restClient;
    private final RestClientBuilder clientBuilder;
    private Integer shard = 1;
    private Integer bulkActions = 1000;
    private Integer concurrentRequests = 10;
    private Integer flushInterval = 5;
    private Long bulkSize = 5L;
    private RestHighLevelClient highClient;


    public ElasticSearchUtil(RestClientBuilder clientBuilder) {
        this.clientBuilder = clientBuilder;
        this.restClient = clientBuilder.build();
        this.highClient = new RestHighLevelClient(this.clientBuilder);
    }

    /**
     * 创建pipeLine管道
     *
     * @param source
     * @param id
     */
    @SneakyThrows(value = IOException.class)
    public void createPipeLine(String source, String id) {
        PutPipelineRequest request = new PutPipelineRequest(id, new BytesArray(source.getBytes(StandardCharsets.UTF_8)), XContentType.JSON);
        Assert.isTrue(highClient.ingest().putPipeline(request, requestOptions).isAcknowledged(), "es 创建pipeLine失败，请检查");
    }


    /**
     * 创建批量插入处理器
     *
     * @return
     */
    AtomicInteger shardId = new AtomicInteger(-1);


    public BulkProcessor createBulkProcessor() {
        BulkProcessor.Listener listener = new BulkProcessor.Listener() {
            @Override
            public void beforeBulk(long executionId, BulkRequest request) {
                int numberOfActions = request.numberOfActions();
                log.debug("Executing bulk [{}] with {} requests", executionId, numberOfActions);
            }

            @Override
            public void afterBulk(long executionId, BulkRequest request,
                                  BulkResponse response) {
                if (response.hasFailures()) {
                    log.warn("数据插入es错误：" + response.buildFailureMessage());
                } else {
                    log.info("数据插入es成功...bulk size={},time={}", response.getItems().length, response.getTook());
                }
            }

            @Override
            public void afterBulk(long executionId, BulkRequest request,
                                  Throwable failure) {
                log.error("Failed to execute bulk", failure);
                if (failure instanceof IllegalStateException) {
                    log.warn("尝试重连...");
                    highClient = new RestHighLevelClient(clientBuilder);
                }
            }
        };
        BulkProcessor.Builder builder = BulkProcessor.builder((request, bulkListener) -> highClient.bulkAsync(request, requestOptions, bulkListener), listener, "xiot-device-bulk-processor");
        //设置在发生故障时，重试3次，并指数级地增加延迟时间（第一次重试延迟100ms，第二次延迟200ms，第三次延迟400ms）
        builder.setBackoffPolicy(BackoffPolicy.exponentialBackoff(TimeValue.timeValueMillis(100L), 3));
        //每达到 bulkActions 个request执行一次bulk
        builder.setBulkActions(bulkActions);
        //每 flushInterval 秒执行一次bulk
        builder.setFlushInterval(TimeValue.timeValueSeconds(flushInterval));
        //每达到 bulkSize M的数据量，执行一次bulk
        builder.setBulkSize(new ByteSizeValue(bulkSize, ByteSizeUnit.MB));
        //默认是1，表示积累bulk requests和发送bulk是异步的，其数值表示发送bulk的并发线程数，设置为0表示二者同步的
        builder.setConcurrentRequests(concurrentRequests);
        String routing = (shardId.incrementAndGet()) % shard + "";
        builder.setGlobalRouting(routing);
        //log.error("routing: "+routing+" Shard: " + shard + " bulkActions: "+bulkActions+" bulkSize: "+bulkSize+" flushInterval: "+flushInterval);
        return builder.build();
    }


    /**
     * 查询数据
     *
     * @param index
     * @param builder
     * @return
     */
    public SearchResponse search(String index, SearchSourceBuilder builder) {
        try {
            SearchRequest searchRequest = new SearchRequest(index);
            searchRequest.source(builder);
            searchRequest.indicesOptions(IndicesOptions.lenientExpandOpen());
            //最长获取结果超时时间
            builder.timeout(new TimeValue(60, TimeUnit.SECONDS));
            return highClient.search(searchRequest, requestOptions);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public SearchResponse search(String index, SearchSourceBuilder builder, Scroll scroll) {
        try {
            SearchRequest searchRequest = new SearchRequest(index);
            searchRequest.source(builder);
            searchRequest.scroll(scroll);
            searchRequest.indicesOptions(IndicesOptions.lenientExpandOpen());
            //最长获取结果超时时间
            builder.timeout(new TimeValue(60, TimeUnit.SECONDS));
            return highClient.search(searchRequest, requestOptions);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public SearchResponse scroll(SearchScrollRequest scrollRequest) {
        try {
            return highClient.scroll(scrollRequest, requestOptions);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public Long count(String index, QueryBuilder builder) {
        try {
            CountRequest searchRequest = new CountRequest(index);
            searchRequest.query(builder);
            searchRequest.indicesOptions(IndicesOptions.lenientExpandOpen());
            return highClient.count(searchRequest, requestOptions).getCount();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public ClearScrollResponse clearScroll(ClearScrollRequest clearScrollRequest) {
        try {
            ClearScrollResponse clearScrollResponse = highClient.clearScroll(clearScrollRequest, requestOptions);
            if (!clearScrollResponse.isSucceeded()) {
                log.warn("es 游标清除失败：{}", clearScrollResponse);
            }
            return clearScrollResponse;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    /*public <T> List<T> sqlSearch(String method, String sqlBody, Class<T> clazz) throws IOException, InstantiationException, IllegalAccessException {
        Request request = new Request(method, "/_sql");
        request.setJsonEntity(sqlBody);
        Response response = restClient.performRequest(request);
        String responseBody = EntityUtils.toString(response.getEntity());
        JSONObject object = JSON.parseObject(responseBody);
        List<T> list = new ArrayList<>();
        JSONArray rows = object.getJSONArray("rows");
        for (Object row : rows) {
            JSONObject value = (JSONObject) row;
            T instance = clazz.newInstance();
            List<String> key = object.getJSONArray("columns").stream().map(e -> {
                JSONObject col = (JSONObject) e;
                return col.getString("name");
            }).collect(Collectors.toList());
            for (int i = 0; i < key.size(); i++) {
                Field field = ReflectUtil.getField(clazz, key.get(i));
                if (field != null) {
                    Method setMethod = ReflectUtil.getMethodByNameIgnoreCase(clazz, "set" + field.getName());
                    ReflectUtil.invoke(instance, setMethod, value.get(i));
                }
            }
            list.add(instance);
        }
        return list;
    }*/

    public List<Map<String, Object>> sqlSearch(String method, String sqlBody) throws IOException {
        Request request = new Request(method, "/_sql");
        request.setJsonEntity(sqlBody);
        Response response = restClient.performRequest(request);
        String responseBody = EntityUtils.toString(response.getEntity());
        JSONObject object = JSON.parseObject(responseBody);
        List<Map<String, Object>> list = new ArrayList<>();
        JSONArray rows = object.getJSONArray("rows");
        for (Object row : rows) {
            Map<String, Object> map = new HashMap<>();
            JSONArray value = (JSONArray) row;
            List<String> key = object.getJSONArray("columns").stream().map(e -> {
                JSONObject col = (JSONObject) e;
                return col.getString("name");
            }).collect(Collectors.toList());
            for (int i = 0; i < key.size(); i++) {
                if ("timestamp".equals(key.get(i))) {
                    map.put(key.get(i), value.getLong(i));
                } else {
                    map.put(key.get(i), value.get(i));
                }
            }
            list.add(map);
        }
        return list;
    }

    /**
     * 创建索引
     *
     * @param index
     * @throws IOException
     */

    public void createIndex(String index, XContentBuilder builder) {
        try {
            index = index.toLowerCase();
            if (!ifExists(index)) {
                CreateIndexRequest request = new CreateIndexRequest(index);
                request.mapping(builder);
                request.settings(getSettingBuilder());
                CreateIndexResponse indexResponse = highClient.indices().create(request, requestOptions);
                if (indexResponse.isAcknowledged()) log.info("创建ES索引成功，index={}", indexResponse.index());
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 根据指定列定义创建Index
     *
     * @param esIndex
     * @param columns
     */
    public void createIndex(String esIndex, List<JSONObject> columns, boolean isProp) {
        //没有的话进行创建
        if (!ifExists(esIndex)) {
            createIndex(esIndex, getMappingConf(columns, isProp));
        } else {
            //有的话 进行修改
            MappingMetadata mappingMetadata = getIndex(esIndex).getMappings().get(esIndex);
            JSONObject properties = JSON.parseObject(mappingMetadata.source().toString()).getJSONObject(MAPPING_PROPERTIES);
            // 过滤掉原来就存在的字段，只留下需要新增的字段
            columns = columns.stream().filter(o -> {
                        JSONObject dataType = o.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE);
                        String sign = o.getString(MetaDataConstant.MODEL_METRIC);
                        String type = isProp ? dataType.getString(MetaDataConstant.MODEL_TYPE) : o.getString(MetaDataConstant.MODEL_TYPE);
                        if (MetaDataConstant.METADATA_DATATYPE_STRUCT.equals(type)) {
                            JSONObject childConf = properties.getJSONObject(sign);
                            JSONObject childProps = childConf == null ? new JSONObject() : childConf.getJSONObject(MAPPING_PROPERTIES);
                            List<JSONObject> structDto = o.getJSONArray(MetaDataConstant.MODEL_STRUCT).toJavaList(JSONObject.class);
                            structDto = structDto.stream().filter(child -> !childProps.containsKey(child.getString(MetaDataConstant.MODEL_METRIC))).collect(Collectors.toList());
                            if (CollUtil.isNotEmpty(structDto)) {
                                o.put(MetaDataConstant.MODEL_STRUCT, structDto);
                                return true;
                            } else
                                return false;
                        } else if (sign.contains(".")) {
                            String[] split = sign.split("\\.");
                            int i = 1;
                            JSONObject jsonObject = properties.getJSONObject(split[i - 1]);
                            while (i < split.length) {
                                jsonObject = jsonObject.getJSONObject("properties");
                                if (jsonObject == null) return true;
                                if (jsonObject.containsKey(split[i])) {
                                    if (i == split.length - 1) return false;
                                    else {
                                        jsonObject = jsonObject.getJSONObject(split[i]);
                                        i++;
                                    }
                                } else return false;
                            }
                            return true;
                        } else return !properties.containsKey(sign);
                    })
                    .collect(Collectors.toList());
            if (CollUtil.isNotEmpty(columns)) {
                updateIndex(esIndex, columns, isProp);
            }
        }
    }

    /**
     * 获取index 配置
     *
     * @param index
     * @return
     */
    private GetIndexResponse getIndex(String index) {
        try {
            return highClient.indices().get(new GetIndexRequest(index), requestOptions);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void updateIndex(String esIndex, List<JSONObject> columns, boolean isProp) {
        try {
            PutMappingRequest putMappingRequest = new PutMappingRequest(esIndex);
            putMappingRequest.source(getMappingConf(columns, isProp));
            AcknowledgedResponse response = highClient.indices().putMapping(putMappingRequest, requestOptions);
            if (response.isAcknowledged()) log.info("index={} 修改成功", esIndex);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public XContentBuilder getMappingConf(List<JSONObject> columns, boolean isProp) {
        try {
            XContentBuilder builder = XContentFactory.jsonBuilder();
            builder.startObject();
            builder.field("dynamic", false);
            builder.startObject("properties");
            setFieldType(columns, builder, null, isProp);
            setFileType(builder, TIME_FIELD, "date");
            setFileType(builder, "deviceNo", "keyword");
            if (!isProp) {
                setFileType(builder, "eventType", "keyword");
                setFileType(builder, "eventName", "keyword", e -> {
                    try {
                        e.field("index", "false");
                    } catch (IOException ex) {
                        log.error(ex.toString());
                    }
                });
            }
            builder.endObject();
            builder.endObject();
            return builder;
        } catch (IOException e) {
            log.error(e.toString());
            
            throw new IllegalStateException("es 事件字段构建异常");
        }

    }


    /**
     * @param columns
     * @param builder
     * @param parentSign
     * @param isProp     属性和事件参数定义有细微差别
     * @throws IOException
     */
    private void setFieldType(List<JSONObject> columns, XContentBuilder builder, String parentSign, boolean isProp) throws IOException {
        for (JSONObject column : columns) {
            JSONObject dataType = column.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE);
            String type = isProp ? dataType.getString(MetaDataConstant.MODEL_TYPE) : column.getString(MetaDataConstant.MODEL_TYPE);
            String sign = StrUtil.isNotBlank(parentSign) ? parentSign + "." + column.getString(MetaDataConstant.MODEL_METRIC) : "" + column.getString(MetaDataConstant.MODEL_METRIC);
            switch (type) {
                case MetaDataConstant.METADATA_DATATYPE_BOOL:
                    setFileType(builder, sign, "short", e -> {
                        try {
                            e.field("index", column.getBooleanValue("index"));
                        } catch (IOException ex) {
                            log.error(ex.toString());
                        }
                    });
                    break;
                case MetaDataConstant.METADATA_DATATYPE_INT:
                    setFileType(builder, sign, "integer", e -> {
                        try {
                            e.field("index", column.getBooleanValue("index"));
                        } catch (IOException ex) {
                            log.error(ex.toString());
                        }
                    });
                    break;
                case MetaDataConstant.METADATA_DATATYPE_FLOAT:
                    setFileType(builder, sign, "float", e -> {
                        try {
                            e.field("index", column.getBooleanValue("index"));
                        } catch (IOException ex) {
                            log.error(ex.toString());
                        }
                    });
                    break;
                case MetaDataConstant.METADATA_DATATYPE_ENUM:
                    setFileType(builder, sign, "text", e -> {
                        try {
                            e.field("index", column.getBooleanValue("index"));
                        } catch (IOException ex) {
                            log.error(ex.toString());
                        }
                    });
                    break;
                case MetaDataConstant.METADATA_DATATYPE_STRUCT:
                    List<JSONObject> childColumns = column.getJSONArray(MetaDataConstant.MODEL_STRUCT).toJavaList(JSONObject.class);
                    setFieldType(childColumns, builder, sign, isProp);
                    break;
                case MetaDataConstant.METADATA_DATATYPE_TEXT:
                    Boolean index = column.getBoolean("index");
                    //字符串类型默认索引，除非特殊说明不索引
                    if (index == null || index) setFileType(builder, sign, "keyword");
                    else setFileType(builder, sign, "text", e -> {
                        try {
                            e.field("index", false);
                        } catch (IOException ex) {
                            log.error(ex.toString());
                        }
                    });
                    break;
                case MetaDataConstant.METADATA_DATATYPE_TIME:
                    setFileType(builder, sign, "date", e -> {
                        try {
                            String format = column.getString("format");
                            if (StrUtil.isNotBlank(format)) {
                                e.field("format", format);
                            }
                        } catch (IOException ex) {
                            log.error(ex.toString());
                        }
                    });
                    break;
                case MetaDataConstant.METADATA_DATATYPE_IMAGE:
                    setFileType(builder, sign, "text", e -> {
                        try {
                            e.field("index", false);
                        } catch (IOException ex) {
                            log.error(ex.toString());
                        }
                    });
                    break;
                default:
                    log.warn("不存在的物模型属性类型");
                    break;
            }
        }
    }

    /**
     * 判断index是否存在
     *
     * @param index
     * @return
     */
    @SneakyThrows(value = IOException.class)
    public boolean ifExists(String index) {
        GetIndexRequest request = new GetIndexRequest(index);
        request.local(false);
        request.humanReadable(true);
        request.includeDefaults(false);
        return highClient.indices().exists(request, requestOptions);
    }

    private Settings.Builder getSettingBuilder() {
        return Settings.builder()
                .put("index.refresh_interval", "60s")
                .put("index.indexing.slowlog.threshold.index.debug", "2s")
                .put("index.translog.flush_threshold_size", "4096mb")
                .put("index.translog.sync_interval", "120s")
                .put("index.translog.durability", "async")
                .put("index.max_result_window", 100000)
                .put("index.number_of_replicas", NUMBER_OF_REPLICAS)
                .put("index.number_of_shards", shard)
                .put("index.codec", "best_compression")
                .put("index.merge.policy.segments_per_tier", 24)
                .put("index.merge.policy.max_merged_segment", "1gb")
                ;
    }

    /**
     * 属性字段定义
     *
     * @return
     * @throws IOException
     */
    public XContentBuilder getPropMappingBuilder() {
        try {
            XContentBuilder builder = XContentFactory.jsonBuilder();
            builder.startObject();
            builder.field("dynamic", false);
            builder.startObject("properties");
            setFileType(builder, "deviceNo", "keyword");
            setFileType(builder, "metric", "keyword");
            setFileType(builder, "value", "keyword", e -> {
                try {
                    e.field("index", false);
                } catch (IOException ex) {
                    log.error(ex.toString());
                }
            });
            setFileType(builder, "numValue", "double", e -> {
                try {
                    e.field("index", false);
                } catch (IOException ex) {
                    log.error(ex.toString());
                }
            });
            setFileType(builder, "timestamp", "date");
            builder.endObject();
            builder.endObject();
            return builder;
        } catch (IOException e) {
            log.error(e.toString());
            
            throw new IllegalStateException("es 属性字段构建异常");
        }
    }

    public void setFileType(XContentBuilder builder, String field, String type) throws IOException {
        setFileType(builder, field, type, null);
    }

    public void setFileType(XContentBuilder builder, String field, String type, Consumer<XContentBuilder> consumer) throws IOException {
        builder.startObject(field);
        builder.field("type", type);
        if (consumer != null) {
            consumer.accept(builder);
        }
        builder.endObject();
    }


}
