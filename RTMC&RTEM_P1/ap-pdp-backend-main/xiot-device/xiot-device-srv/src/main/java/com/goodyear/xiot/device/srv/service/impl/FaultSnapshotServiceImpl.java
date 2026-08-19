package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.web.frontend.snapshot.FaultDetailVo;
import com.goodyear.xiot.device.srv.web.frontend.snapshot.FaultSnapshotRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.elasticsearch.action.admin.indices.create.CreateIndexResponse;
import org.elasticsearch.action.admin.indices.exists.indices.IndicesExistsRequest;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.search.ClearScrollRequest;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.mapper.FaultSnapshotMapper;
import com.goodyear.xiot.device.srv.service.FaultSnapshotDetailService;
import com.goodyear.xiot.device.srv.service.FaultSnapshotService;
import org.elasticsearch.action.admin.indices.create.CreateIndexRequest;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.action.support.master.AcknowledgedResponse;
import org.elasticsearch.client.IndicesClient;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;

import org.elasticsearch.client.indices.GetIndexRequest;

import org.elasticsearch.common.settings.Settings;
import org.elasticsearch.common.xcontent.XContentBuilder;
import org.elasticsearch.common.xcontent.XContentFactory;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.Scroll;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * 故障快照 服务实现类
 */
@Service
@Transactional(rollbackFor = Exception.class)
@Slf4j
public class FaultSnapshotServiceImpl extends ServiceImpl<FaultSnapshotMapper, FaultSnapshot> implements FaultSnapshotService {

    @Autowired //NOSONAR
    private FaultSnapshotDetailService faultSnapshotDetailService;
    @Autowired //NOSONAR
    private FaultSnapshotMapper faultSnapshotMapper;
    private static final String STATUS_PENDING = "0"; // 待同步
    private static final String STATUS_SYNCING = "1"; // 同步
    private static final String STATUS_SUCCESS = "2";// 同步成功
    private static final String STATUS_FAILURE = "3";// 同步失败
    // 直接通过构造函数注入 RestHighLevelClient
    private final RestHighLevelClient esClient;
    private final ObjectMapper objectMapper;
    private final ExecutorService executorService = Executors.newFixedThreadPool(10);

    public FaultSnapshotServiceImpl(RestHighLevelClient esClient) {
        this.esClient = esClient;
        this.objectMapper = new ObjectMapper();
    }

    private static final String NEW_INDEX_NAME = "fault_metrics_snapshot";
    private static final String[] SOURCE_INDEXES = {"device_metrics", "device_metrics_electricity", "es-mixer_metric"};

    /**
     * 公共方法：根据snapshotId批量迁移数据
     */
    @Override
    public void migrateFaultData(Long snapshotId, Date startTime, Date endTime) throws IOException {
        // 1. 找到所有需要同步的子表记录
        List<FaultSnapshotDetail> details = faultSnapshotDetailService.list(
                Wrappers.<FaultSnapshotDetail>lambdaQuery().eq(FaultSnapshotDetail::getSnapshotId, snapshotId)
        );

        // 2. 循环调用单个迁移方法
        for (FaultSnapshotDetail detail : details) {
            this.migrateFaultDataSingle(detail, startTime, endTime);
        }
    }

    /**
     * 私有方法：迁移单条fault_snapshot_detail记录的数据
     */
    public void migrateFaultDataSingle(FaultSnapshotDetail detail, Date startTime, Date endTime) {
        // 增加异常捕获，确保即使发生异常也能设置状态
        try {
            ensureNewIndexWithMapping();
            int savedCount = 0;
            Long startTimestamp = startTime.getTime();
            Long endTimestamp = endTime.getTime();
            String dataPointId = detail.getDataPointId();
            if (!StringUtils.hasText(dataPointId)) {
                // 如果数据点ID为空，直接返回，并设置失败状态
                detail.setSyncType(STATUS_FAILURE);
                return;
            }

            final Scroll scroll = new Scroll(TimeValue.timeValueMinutes(10L));
            SearchRequest searchRequest = new SearchRequest(SOURCE_INDEXES);
            searchRequest.scroll(scroll);

            SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
            BoolQueryBuilder boolQuery = QueryBuilders.boolQuery()
                    .must(QueryBuilders.termQuery("metric.keyword", dataPointId))
                    .filter(QueryBuilders.rangeQuery("timestamp").gte(startTimestamp).lte(endTimestamp));

            searchSourceBuilder.query(boolQuery);
            searchSourceBuilder.size(1000); // 每次获取 1000 条数据
            searchRequest.source(searchSourceBuilder);

            SearchResponse searchResponse = esClient.search(searchRequest, RequestOptions.DEFAULT);
            String scrollId = searchResponse.getScrollId();

            do {
                BulkRequest bulkRequest = new BulkRequest();
                for (SearchHit hit : searchResponse.getHits().getHits()) {
                    Map<String, Object> sourceAsMap = hit.getSourceAsMap();
                    IndexRequest indexRequest = new IndexRequest(NEW_INDEX_NAME)
                            .id(dataPointId + "-" + sourceAsMap.get("timestamp"))
                            .source(sourceAsMap);
                    bulkRequest.add(indexRequest);
                }

                if (bulkRequest.numberOfActions() > 0) {
                    esClient.bulk(bulkRequest, RequestOptions.DEFAULT);
                    savedCount += bulkRequest.numberOfActions(); // 增加保存计数
                }

                SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                scrollRequest.scroll(scroll);
                searchResponse = esClient.scroll(scrollRequest, RequestOptions.DEFAULT);
                scrollId = searchResponse.getScrollId();

            } while (searchResponse.getHits().getHits().length != 0);

            // 1. 创建 ClearScrollRequest 对象
            ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
            // 2. 使用 addScrollId() 方法添加 scrollId
            clearScrollRequest.addScrollId(scrollId);
            // 3. 调用 clearScroll 方法来清空游标
            esClient.clearScroll(clearScrollRequest, RequestOptions.DEFAULT);

            // 根据保存数量设置最终状态
            if (savedCount > 0) {
                log.info("数据点ID {} 的数据迁移完成，共保存 {} 条数据", dataPointId, savedCount);
                detail.setSyncType(STATUS_SUCCESS); // 只有保存了数据才算成功
            } else {
                log.warn("数据点ID {} 的数据迁移完成，但没有找到任何数据", dataPointId);
                detail.setSyncType(STATUS_FAILURE); // 没有找到数据，设置为无数据状态
            }
        } catch (Exception e) {
            // 捕获任何异常，并设置失败状态
            log.error("数据点ID {} 的数据迁移失败", detail.getDataPointId(), e);
            detail.setSyncType(STATUS_FAILURE);
        }
    }

    public void ensureNewIndexWithMapping() throws IOException {
        String indexName = "fault_metrics_snapshot";
        IndicesClient indicesClient = esClient.indices();

        // 使用 GetIndexRequest 替代 IndicesExistsRequest
        GetIndexRequest getIndexRequest = new GetIndexRequest(indexName);

        // 检查索引是否存在
        boolean exists = indicesClient.exists(getIndexRequest, RequestOptions.DEFAULT);

        if (exists) {
            System.out.println("索引 " + indexName + " 已经存在，跳过创建。");
            return;
        }

        // 如果索引不存在，则继续创建
        log.info("索引 {} 不存在，开始创建。", indexName);
        CreateIndexRequest request = new CreateIndexRequest(indexName);



        // 设置索引的分片和副本数
        request.settings(Settings.builder()
                .put("index.number_of_shards", 3)
                .put("index.number_of_replicas", 1)
        );
        // 使用废弃的 simplified mapping 方法
        request.mapping("_doc", // 文档类型名，通常为 "_doc"
                "properties", "type=object",
                "area", "type=keyword",
                "subPartName", "type=keyword",
                "metric", "type=keyword",
                "plant", "type=keyword",
                "mu", "type=keyword",
                "equipmentName", "type=keyword",
                "deviceNo", "type=keyword",
                "value", "type=float",
                "DateTime", "type=date",
                "equipmentPartName", "type=keyword",
                "productNo", "type=keyword",
                "timestamp", "type=date,format=epoch_millis"
        );
        // 执行创建索引请求
        CreateIndexResponse createIndexResponse = esClient.indices().create(request, RequestOptions.DEFAULT);

        if (createIndexResponse.isAcknowledged()) {
            System.out.println("索引创建成功: " + indexName);
        } else {
            System.out.println("索引创建失败: " + indexName);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addSnapshotAndDetails(FaultSnapshotRequest request) {
        FaultSnapshot snapshot = request.getSnapshot();
        // 设置主表状态为待同步
        snapshot.setSyncType(STATUS_PENDING);
        this.save(snapshot); // 保存主表，获取ID

        List<FaultSnapshotDetail> details = request.getDetails();
        if (details != null && !details.isEmpty()) {
            for (FaultSnapshotDetail detail : details) {
                // 设置子表关联ID和状态
                detail.setSnapshotId(snapshot.getId());
                detail.setSyncType(STATUS_PENDING);
            }
            faultSnapshotDetailService.saveBatch(details); // 批量保存子表
        }
        return snapshot.getId();
    }

    @Override
    public FaultSnapshotRequest updateSnapshotAndDetails(FaultSnapshotRequest request) {
        // 1. 更新主表
        FaultSnapshot snapshot = request.getSnapshot();
        this.updateById(snapshot);
        // 注意：snapshot 此时仍是更新前的值，但我们将在最后重新查询。

        // 2. 批量保存或更新子表
        List<FaultSnapshotDetail> details = request.getDetails();
        // 关键：新增记录的 ID 在此步骤中被回填到 details 列表的对象中
        faultSnapshotDetailService.saveOrUpdateBatch(details);

        // 3. 提取所有子表详情的 ID (包含新增回填的ID和更新原有的ID)
        List<Long> detailIds = details.stream()
                .map(FaultSnapshotDetail::getId)
                .collect(Collectors.toList());

        // 4. 重新查询主表（获取数据库最新值，如更新时间）
        FaultSnapshot updatedSnapshot = this.getById(snapshot.getId());

        // 5. 重新查询子表（获取数据库最新值，确保所有字段都已同步）
        // listByIds 基于所有 ID 重新查询，自然包含所有新增的记录
        List<FaultSnapshotDetail> updatedDetails = new ArrayList<>();
        if (!detailIds.isEmpty()) {
            updatedDetails = faultSnapshotDetailService.listByIds(detailIds);
        }

        // 6. 封装并返回新的请求对象
        FaultSnapshotRequest faultSnapshotRequest = new FaultSnapshotRequest();
        faultSnapshotRequest.setSnapshot(updatedSnapshot);
        faultSnapshotRequest.setDetails(updatedDetails);

        return faultSnapshotRequest;
    }
    @Override
    public void syncData(Long snapshotId) {
        // 使用 CompletableFuture.runAsync() 提交任务
        CompletableFuture.runAsync(() -> {
            try {
                // 1. 获取快照，设置状态为“同步中”
                FaultSnapshot snapshot = faultSnapshotMapper.selectById(snapshotId);
                if (snapshot == null) {
                    log.warn("ID为 {} 的故障快照未找到，无法执行ES查询。", snapshotId);
                    return;
                }
                snapshot.setSyncType(STATUS_SYNCING); // 状态：同步中
                this.updateById(snapshot);

                // 2. 找到所有需要同步的子表记录
//                List<FaultSnapshotDetail> detailsToSync = faultSnapshotDetailService.list(
//                        Wrappers.<FaultSnapshotDetail>lambdaQuery().eq(FaultSnapshotDetail::getSnapshotId, snapshotId)
//                                .ne(FaultSnapshotDetail::getSyncType,STATUS_SUCCESS)
//                );
                List<FaultSnapshotDetail> detailsToSync = faultSnapshotDetailService.list(
                        Wrappers.<FaultSnapshotDetail>lambdaQuery()
                                .eq(FaultSnapshotDetail::getSnapshotId, snapshotId)
                                .and(wrapper -> wrapper.ne(FaultSnapshotDetail::getSyncType, STATUS_SUCCESS)
                                        .or()  // 使用OR条件
                                        .isNull(FaultSnapshotDetail::getSyncType))  // 或者是null值
                );
                // 3. 循环同步每条子表记录
                boolean allDetailsSyncedSuccessfully = true;
                for (FaultSnapshotDetail detail : detailsToSync) {
                    try {
                        this.migrateFaultDataSingle(detail, snapshot.getStartTime(), snapshot.getEndTime());
                    } catch (Exception e) {
                        log.error("数据点ID {} 的数据迁移失败", detail.getDataPointId(), e);
                        detail.setSyncType(STATUS_FAILURE); // 状态：失败
                        allDetailsSyncedSuccessfully = false;
                    }
                    faultSnapshotDetailService.updateById(detail);
                    if (!detail.getSyncType().equals(STATUS_SUCCESS)) {
                        allDetailsSyncedSuccessfully = false;
                    }
                }

                // 4. 根据子表同步结果更新主表状态
                if (allDetailsSyncedSuccessfully) {
                    snapshot.setSyncType(STATUS_SUCCESS); // 状态：成功
                } else {
                    snapshot.setSyncType(STATUS_FAILURE); // 状态：失败
                }
                this.updateById(snapshot);
                log.info("ID为 {} 的故障快照数据同步任务已完成。", snapshotId);
            } catch (Exception e) {
                // 如果任务本身执行异常，更新主表状态为失败
                log.error("ID为 {} 的故障快照数据同步任务执行异常", snapshotId, e);
                FaultSnapshot snapshot = new FaultSnapshot();
                snapshot.setId(snapshotId);
                snapshot.setSyncType(STATUS_FAILURE); // 状态：失败
                this.updateById(snapshot);
            }
        }, executorService);
    }

    @Override
    public List<FaultDetailVo> queryDataBySnapshotId(Long snapshotId) throws IOException {
        FaultSnapshot snapshot = this.getById(snapshotId);
        if (snapshot == null) {
            log.warn("ID为 {} 的故障快照未找到，无法执行ES查询。", snapshotId);
            return Collections.emptyList();
        }

        List<FaultSnapshotDetail> details = faultSnapshotDetailService.list(
                Wrappers.<FaultSnapshotDetail>lambdaQuery().eq(FaultSnapshotDetail::getSnapshotId, snapshotId)
        );
        List<String> dataPointIds = details.stream()
                .map(FaultSnapshotDetail::getDataPointId)
                .collect(Collectors.toList());

        if (CollectionUtils.isEmpty(dataPointIds)) {
            log.warn("ID为 {} 的快照未找到任何故障详情。返回空列表。", snapshotId);
            return Collections.emptyList();
        }

        Date startTime = snapshot.getStartTime();
        Date endTime = snapshot.getEndTime();
        return executeEsQuery(dataPointIds, startTime, endTime);
    }

    /**
     * 按单个dataPointId查询，主要供导出使用
     */
    @Override
    public List<FaultDetailVo> queryDataForSingleDataPoint(Long snapshotId, String dataPointId) throws IOException {
        FaultSnapshot snapshot = this.getById(snapshotId);
        if (snapshot == null) {
            log.warn("ID为 {} 的故障快照未找到，无法执行ES查询。", snapshotId);
            return Collections.emptyList();
        }
        Date startTime = snapshot.getStartTime();
        Date endTime = snapshot.getEndTime();

        return executeEsQuery(Collections.singletonList(dataPointId), startTime, endTime);
    }

    @Override
    public List<FaultDetailVo> getDataById(String dataPointId,Date startTime, Date endTime) throws IOException {


        return executeEsQueryGet(Collections.singletonList(dataPointId), startTime, endTime);
    }


    /**
     * 封装的ES查询公共方法，使用terms查询
     */
    private List<FaultDetailVo> executeEsQuery(List<String> dataPointIds, Date startTime, Date endTime) throws IOException {
        final Scroll scroll = new Scroll(TimeValue.timeValueMinutes(10L));
        SearchRequest searchRequest = new SearchRequest(NEW_INDEX_NAME);
        searchRequest.scroll(scroll);

        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        searchSourceBuilder.size(1000); // 设置每次拉取的数据量

        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery()
                .must(QueryBuilders.termsQuery("metric", dataPointIds));

        if (startTime != null && endTime != null) {
            boolQuery.filter(QueryBuilders.rangeQuery("timestamp")
                    .gte(startTime.getTime())
                    .lte(endTime.getTime()));
        }
        searchSourceBuilder.sort("timestamp", SortOrder.ASC);
        searchSourceBuilder.query(boolQuery);
        searchRequest.source(searchSourceBuilder);

        List<FaultDetailVo> allResults = new ArrayList<>();
        String scrollId = null;

        try {
            SearchResponse searchResponse = esClient.search(searchRequest, RequestOptions.DEFAULT);
            scrollId = searchResponse.getScrollId();
            SearchHit[] hits = searchResponse.getHits().getHits();

            do {
                // 将当前批次的数据添加到总结果列表中
                allResults.addAll(Arrays.stream(hits)
                        .map(hit -> {
                            Map<String, Object> sourceMap = hit.getSourceAsMap();
                            FaultDetailVo vo = new FaultDetailVo();


                            vo.setDateTime(new Date((Long) sourceMap.get("timestamp")));

                            // 健壮地处理 value 字段的类型
                            Object valueObj = sourceMap.get("value");
                            Double value = null;
                            if (valueObj != null) {
                                value = NumberUtils.toDouble(valueObj.toString(), Double.NaN);
                                if (value.isNaN()) {
                                    value = null;
                                }
                            }
                            vo.setValue(value);
                            vo.setMetric((String) sourceMap.get("metric"));
                            return vo;
                        })
                        .collect(Collectors.toList()));

                // 如果没有更多命中，则退出循环
                if (hits.length == 0) {
                    break;
                }

                SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                scrollRequest.scroll(scroll);
                searchResponse = esClient.scroll(scrollRequest, RequestOptions.DEFAULT);
                hits = searchResponse.getHits().getHits();
                scrollId = searchResponse.getScrollId(); // 更新 scrollId
            } while (true);

        } finally {
            // 确保在任何情况下都清空游标
            if (scrollId != null) {
                ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
                clearScrollRequest.addScrollId(scrollId);
                esClient.clearScroll(clearScrollRequest, RequestOptions.DEFAULT);
            }
        }

        return allResults;
    }
    private List<FaultDetailVo> executeEsQueryGet(List<String> dataPointIds, Date startTime, Date endTime) throws IOException {
        final Scroll scroll = new Scroll(TimeValue.timeValueMinutes(10L));
        SearchRequest searchRequest = new SearchRequest(SOURCE_INDEXES);
        searchRequest.scroll(scroll);

        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        searchSourceBuilder.size(1000); // 设置每次拉取的数据量

        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery()
                .must(QueryBuilders.termsQuery("metric.keyword", dataPointIds));

        if (startTime != null && endTime != null) {
            boolQuery.filter(QueryBuilders.rangeQuery("timestamp")
                    .gte(startTime.getTime())
                    .lte(endTime.getTime()));
        }
        searchSourceBuilder.sort("timestamp", SortOrder.ASC);
        searchSourceBuilder.query(boolQuery);
        searchRequest.source(searchSourceBuilder);

        List<FaultDetailVo> allResults = new ArrayList<>();
        String scrollId = null;

        try {
            SearchResponse searchResponse = esClient.search(searchRequest, RequestOptions.DEFAULT);
            scrollId = searchResponse.getScrollId();
            SearchHit[] hits = searchResponse.getHits().getHits();

            do {
                // 将当前批次的数据添加到总结果列表中
                allResults.addAll(Arrays.stream(hits)
                        .map(hit -> {
                            Map<String, Object> sourceMap = hit.getSourceAsMap();
                            FaultDetailVo vo = new FaultDetailVo();


                            vo.setDateTime(new Date((Long) sourceMap.get("timestamp")));

                            Object valueObj = sourceMap.get("value");
                            Double value = null;
                            if (valueObj != null) {
                                value = NumberUtils.toDouble(valueObj.toString(), Double.NaN);
                                if (value.isNaN()) {
                                    value = null;
                                }
                            }
                            vo.setValue(value);
                            vo.setMetric((String) sourceMap.get("metric"));
                            return vo;
                        })
                        .collect(Collectors.toList()));

                // 如果没有更多命中，则退出循环
                if (hits.length == 0) {
                    break;
                }

                SearchScrollRequest scrollRequest = new SearchScrollRequest(scrollId);
                scrollRequest.scroll(scroll);
                searchResponse = esClient.scroll(scrollRequest, RequestOptions.DEFAULT);
                hits = searchResponse.getHits().getHits();
                scrollId = searchResponse.getScrollId(); // 更新 scrollId
            } while (true);

        } finally {
            // 确保在任何情况下都清空游标
            if (scrollId != null) {
                ClearScrollRequest clearScrollRequest = new ClearScrollRequest();
                clearScrollRequest.addScrollId(scrollId);
                esClient.clearScroll(clearScrollRequest, RequestOptions.DEFAULT);
            }
        }

        return allResults;
    }
}