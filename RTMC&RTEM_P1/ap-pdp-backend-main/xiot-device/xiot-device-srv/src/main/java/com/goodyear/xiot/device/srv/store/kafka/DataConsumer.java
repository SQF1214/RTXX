package com.goodyear.xiot.device.srv.store.kafka;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.thread.ThreadFactoryBuilder;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.store.service.IRtDataService;
import com.google.gson.Gson;
import com.goodyear.xiot.com.protocal.channel.Channels;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevEventDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.store.service.IRtDataService;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.utils.Java;
import org.elasticsearch.action.bulk.BulkProcessor;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.VersionType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 〈功能概述〉<br>
 *
 * @className: KafkaConsumer
 * @package: com.goodyear.xiot.device.srv.store.kafka
 * @author: fred
 * @date: 2021/12/27 10:27
 */
@Service
@Slf4j
public class DataConsumer {

    ExecutorService hisDataThreadPool = new ThreadPoolExecutor(10, 20, 1, TimeUnit.MINUTES, new ArrayBlockingQueue<>(200), ThreadFactoryBuilder.create().setNamePrefix("DataConsumer-hisdata-pool-thread-").build(), new ThreadPoolExecutor.CallerRunsPolicy());
    //ExecutorService hisDataThreadPool = Executors.newCachedThreadPool(ThreadFactoryBuilder.create().setNamePrefix("DataConsumer-hisdata-pool-thread-").build());
    ExecutorService redisThreadPool = new ThreadPoolExecutor(8, 16, 1, TimeUnit.MINUTES, new ArrayBlockingQueue<>(40), ThreadFactoryBuilder.create().setNamePrefix("DataConsumer-redis-pool-thread-").build(), new ThreadPoolExecutor.DiscardOldestPolicy());
    @Resource
    private IRtDataService iRtDataService;
    @Resource
    private Gson gson;
    @Resource
    private IHisDataStoragePolicyUtil iHisDataStoragePolicyUtil;
    @Resource(name = "redisStringTemplate")
    private RedisTemplate<String, String> redisTemplate;
    @Resource
    private ElasticSearchUtil esUtil;

    /**
     * goodyear
     */
    @KafkaListener(
            topicPattern = "property-send-goodyear",
            properties = {
                    "max.partition.fetch.bytes=1048576",       // 1MB
                    "fetch.max.wait.ms=500",                    // 降低拉取延迟
                    "fetch.min.bytes=1024",                    // 避免空轮询
                    "session.timeout.ms=30000",                // 会话超时30秒
                    "max.poll.interval.ms=300000",             // 处理超时5分钟
                    "heartbeat.interval.ms=3000",              // 心跳间隔3秒
                    "auto.offset.reset=latest",                 // 从最新偏移开始
                    "enable.auto.commit=false"                 // 关闭自动提交
            },
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void recvgoodyaerPropertyPost(List<ConsumerRecord<String, String>> records) {
        log.info("GY设备属性上报 fetch size={}", records.size());
        List<XiotDevPropertyDto> dtoList = records.parallelStream()
                .filter(e -> StrUtil.isNotBlank(e.value()))
                .map(e -> gson.fromJson(e.value(), XiotDevPropertyDto.class))
                .filter(e -> e.getType() != null && e.getType().equals(Message.Type.MODEL_PROPERTY_POST.name()))
                .collect(Collectors.toList());
        if (!dtoList.isEmpty()) {
            redisThreadPool.submit(() -> {
                try {
                    updateGtyRtData(dtoList);
                } catch (Exception e) {
                    log.error(e.toString());

                    log.error("属性 数据存入redis报错：{}", e.getMessage());
                }

            });
            hisDataThreadPool.submit(() -> {
                try {
                    sendToElasticsearch(dtoList);
                } catch (Exception e) {
                    log.error(e.toString());

                    log.error("属性 存入hisData报错：{}", e.getMessage());
                }
            });

        }
    }

    private void updateGtyRtData(List<XiotDevPropertyDto> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return;
        }
        for (XiotDevPropertyDto dto : dtoList) {
            Map<String, Object> properties = dto.getProperties();

            if (properties == null || properties.isEmpty()) {
                continue;
            }

            String metricKey = (String) properties.get("metric");
            Object metricValue = properties.get("value");
            Long newDateTime = dto.getTimestamp();

            if (metricKey != null) {
                // 1. 从 Redis 查询现有数据
                String existingValueStr = (String) redisTemplate.opsForValue().get(metricKey);

                // 2. 解析现有数据并比较时间戳
                if (StrUtil.isNotBlank(existingValueStr)) {
                    try {
                        JSONObject existingRedisValue = JSONObject.parseObject(existingValueStr);
                        Long existingTime = existingRedisValue.getLong("time");

                        // 如果新时间戳小于或等于现有时间戳，则跳过，不更新
                        if (newDateTime < existingTime) {
                            continue;
                        }
                    } catch (Exception e) {
                        // 如果解析出错，可以认为是无效数据，继续处理新数据
                        log.warn("解析 Redis 现有数据出错，将继续更新：{}", e.getMessage());
                    }
                }

                // 3. 构建新的 Redis value 并存储
                Map<String, Object> newRedisValue = new HashMap<>();
                newRedisValue.put("time", newDateTime);
                newRedisValue.put("value", metricValue);

                try {
                    redisTemplate.opsForValue().set(
                            metricKey,
                            JSONObject.toJSONString(newRedisValue));
                } catch (Exception e) {
                    log.error("属性数据存入 Redis 报错：{}", e.getMessage());
                    log.error(e.getMessage(), e);
                }
            }
        }
    }


    //    private void sendToElasticsearch(List<XiotDevPropertyDto> dtoList) {
//        if (CollUtil.isEmpty(dtoList)) {
//            log.warn("待发送的ES数据列表为空");
//            return;
//        }
//
//        // 1. 获取批量处理器
//        BulkProcessor bulkProcessor = esUtil.createBulkProcessor();
//
//        try {
////            // 2. 遍历DTO列表构建文档
////            for (XiotDevPropertyDto dto : dtoList) {
////                // 2.1 确定目标索引
////                String indexName = determineIndexName(dto.getProductNo());
////
////                // 2.2 合并基础字段和额外字段
////                Map<String, Object> sourceMap = new HashMap<>();
////                sourceMap.putAll(dto.getProperties()); // 原始properties字段
////                sourceMap.put("productNo", dto.getProductNo());
////                sourceMap.put("deviceNo", dto.getDeviceNo());
////                sourceMap.put("timestamp", dto.getTimestamp());
////
////                // 2.3 构建IndexRequest
////                IndexRequest request = new IndexRequest(indexName)
////                        .source(sourceMap, XContentType.JSON);
////
////                // 2.4 添加到批量处理器
////                bulkProcessor.add(request);
////            }
//// 2. 遍历DTO列表构建文档，并按索引名称分组
//            Map<String, List<IndexRequest>> requestsByIndex = new HashMap<>();
//            for (XiotDevPropertyDto dto : dtoList) {
//                // 2.1 确定目标索引
//                String indexName = determineIndexName(dto.getProductNo());
//
//                // 2.2 合并基础字段和额外字段
//                Map<String, Object> sourceMap = new HashMap<>();
//                sourceMap.putAll(dto.getProperties()); // 原始properties字段
//                sourceMap.put("productNo", dto.getProductNo());
//                sourceMap.put("deviceNo", dto.getDeviceNo());
//                sourceMap.put("timestamp", dto.getTimestamp());
//
//                // 2.3 构建IndexRequest
//                IndexRequest request = new IndexRequest(indexName)
//                        .source(sourceMap, XContentType.JSON);
//
//                // 2.4 将请求添加到对应索引的分组列表中
//                requestsByIndex.computeIfAbsent(indexName, k -> new ArrayList<>()).add(request);
//            }
//
//                // 3. 遍历分组后的请求，并将其添加到批量处理器
//            for (Map.Entry<String, List<IndexRequest>> entry : requestsByIndex.entrySet()) {
//                String indexName = entry.getKey();
//                List<IndexRequest> requestsForIndex = entry.getValue();
//
//                // 可以选择在这里记录每个索引将要处理的文档数量
//                // log.debug("索引 '{}' 将添加 {} 个文档到批量处理器", indexName, requestsForIndex.size());
//
//                for (IndexRequest request : requestsForIndex) {
//                    bulkProcessor.add(request); // 将请求添加到批量处理器
//                }
//            }
//            log.info("成功将{}条设备数据加入ES批量处理器", dtoList.size());
//        } catch (Exception e) {
//            log.error("构建ES请求数据失败", e);
//            throw new RuntimeException("ES数据准备异常", e);
//        } finally {
//            // 3. 确保批量操作执行
//            bulkProcessor.flush();
//        }
//    }
    private void sendToElasticsearch(List<XiotDevPropertyDto> dtoList) {
        if (CollUtil.isEmpty(dtoList)) {
            log.warn("待发送的ES数据列表为空");
            return;
        }

        BulkProcessor bulkProcessor = esUtil.createBulkProcessor(); // 获取已配置监听器的批量处理器

        try {
            Map<String, List<IndexRequest>> requestsByIndex = new HashMap<>();
            for (XiotDevPropertyDto dto : dtoList) {
                String indexName = determineIndexName(dto.getProductNo());
                Map<String, Object> sourceMap = new HashMap<>();
                sourceMap.putAll(dto.getProperties());
                sourceMap.put("productNo", dto.getProductNo());
                sourceMap.put("deviceNo", dto.getDeviceNo());
                sourceMap.put("timestamp", dto.getTimestamp());
                // 根据索引名进行判断
                if ("device_metrics".equals(indexName)||
                "es-mixer_metric".equals(indexName)||
                "device_metrics_electricity".equals(indexName)||
                "device_metrics_electricity_ms".equals(indexName)||
                "ext3_vibration".equals(indexName)||
                "ext3_line_in_prod".equals(indexName)
                ) {
                    // 如果索引是 device_metrics，则对属性进行类型转换
                    Map<String, Object> properties = new HashMap<>();
                    for (Map.Entry<String, Object> entry : dto.getProperties().entrySet()) {
                        Object value = entry.getValue();
                        // 检查 value 是否为数字类型
                        if (value instanceof Number) {
                            // 将所有数字类型都转换为 Float
                            properties.put(entry.getKey(), ((Number) value).floatValue());
                        } else {
                            // 非数字类型保持不变
                            properties.put(entry.getKey(), value);
                        }
                    }
                    sourceMap.putAll(properties);
                } else {
                    // 如果不是 device_metrics，则直接使用原始属性
                    sourceMap.putAll(dto.getProperties());
                }
                IndexRequest request = new IndexRequest(indexName)
                        .source(sourceMap, XContentType.JSON);

                requestsByIndex.computeIfAbsent(indexName, k -> new ArrayList<>()).add(request);
            }

            for (Map.Entry<String, List<IndexRequest>> entry : requestsByIndex.entrySet()) {
                for (IndexRequest request : entry.getValue()) {
                    bulkProcessor.add(request);
                }
            }
            log.info("成功将{}条设备数据加入ES批量处理器", dtoList.size());

            // **重要：** 如果要确保此批次的数据完全处理完再进行后续操作（如 Kafka 偏移量提交），
            // 则需要等待 bulkProcessor 完成。
            // 使用 awaitClose() 会阻塞当前线程直到所有排队的请求都已处理或超时。
            // 考虑其对 Kafka 消息处理速度的影响。
            bulkProcessor.awaitClose(3, TimeUnit.SECONDS); // 例如，等待 30 秒

        } catch (Exception e) { // NOSONAR
            log.error("构建ES请求数据失败或等待批量处理完成时异常", e);
            throw new RuntimeException("ES数据准备或发送异常", e);
        }
    }

    /**
     * 根据productNo确定目标索引名称
     */
    private String determineIndexName(String productNo) {
        // 根据productNo前缀判断目标索引
        if (productNo.equals("PH")
                || productNo.equals("PRESSURE") || productNo.equals("CURRENT")
                || productNo.equals("RTMC-Voltage")
                || productNo.equals("Speed")
                || productNo.equals("Oil")
                || productNo.equals("Temperature")) {
            return "device_metrics";
        } else if (productNo.equals("Electricity")
                || productNo.equals("CA")
                || productNo.equals("Unbalance")
                || productNo.equals("STEAM")) {
            return "device_metrics_electricity";
        } else if (productNo.equals("Electricity_ms")) {
            return "device_metrics_electricity_ms";
        } else if (productNo.equals("EXT3LINEINPROD")) {
            return "ext3_line_in_prod";
        } else if (productNo.equals("RTEM-Humidity")
                || productNo.equals("RTEM-Temperature")) {
            return "es-mixer_metric";
        } else if (productNo.equals("VIBRATION")) {
            return "ext3_vibration";
        }
        else {
            return "other_metrics"; // 其他情况的默认索引
        }
    }

    /**
     * properties 添加consumer属性，修改每个partition批量拉取的最大size=10*1024*1024,需与topic config里面的max.message.bytes一起使用
     *
     * @param records
     */
    //  @KafkaListener(topicPattern = Channels.PROPERTY_POST_CHANNEL + "-.*", properties = {"max.partition.fetch.bytes=10485760"})
    //@KafkaListener(topicPartitions = {
    //        @PartitionOffset(partition = "2", initialOffset = "128241"), @PartitionOffset(partition = "3", initialOffset = "122012")})
    //@TopicPartition(topic = "property-post-send-bbbb",  partitionOffsets = {@PartitionOffset(partition = "2", initialOffset = "4281")})
    //}, properties = {"max.partition.fetch.bytes=10485760"}, groupId = "myGroup")
//    @KafkaListener(
//            topicPattern = Channels.PROPERTY_POST_CHANNEL + "-.*",
//            properties = {
//                    "max.partition.fetch.bytes=1048576",       // 1MB
//                    "fetch.max.wait.ms=500",                    // 降低拉取延迟
//                    "fetch.min.bytes=1024",                    // 避免空轮询
//                    "session.timeout.ms=30000",                // 会话超时30秒
//                    "max.poll.interval.ms=300000",             // 处理超时5分钟
//                    "heartbeat.interval.ms=3000",              // 心跳间隔3秒
//                    "auto.offset.reset=latest",                 // 从最新偏移开始
//                    "enable.auto.commit=false"                 // 关闭自动提交
//            },
//            containerFactory = "kafkaListenerContainerFactory"
//    )
//    public void recvPropertyPost(List<ConsumerRecord<String, String>> records) {
//        log.info("设备属性上报 fetch size={}", records.size());
//        List<XiotDevPropertyDto> dtoList = records.parallelStream()
//                .filter(e -> StrUtil.isNotBlank(e.value()))
//                .map(e -> gson.fromJson(e.value(), XiotDevPropertyDto.class))
//                .filter(e -> e.getType() != null && e.getType().equals(Message.Type.MODEL_PROPERTY_POST.name()))
//                .collect(Collectors.toList());
//        if (!dtoList.isEmpty()) {
//            redisThreadPool.submit(() -> {
//                try {
//                  //  iRtDataService.updateRtData(dtoList);
//                    iRtDataService.updateRtData(updateRtDataCheck(dtoList));
//                } catch (Exception e) {
//                    log.error(e.toString());
//                    
//                    log.error("属性 数据存入redis报错：{}", e.getMessage());
//                }
//
//            });
//            hisDataThreadPool.submit(() -> {
//                try {
//
//                    iHisDataStoragePolicyUtil.updateHisPropertyData(dtoList);
//                } catch (Exception e) {
//                    log.error(e.toString());
//                    
//                    log.error("属性 存入hisData报错：{}", e.getMessage());
//                }
//            });
//
//        }
//    }
    @KafkaListener(topicPattern = Channels.EVENT_POST_CHANNEL + "-.*")
    public void recvEventPost(List<ConsumerRecord<String, String>> records) {
        List<XiotDevEventDto> dtoList = records.stream()
                .map(e -> gson.fromJson(e.value(), XiotDevEventDto.class))
                .filter(e -> e.getType() != null && e.getType().equals(Message.Type.MODEL_EVENT_POST.name()))
                .collect(Collectors.toList());
        log.info("设备事件上报 fetch size={}", records.size());
        if (!dtoList.isEmpty()) {
            hisDataThreadPool.submit(() -> {
                try {
                    iHisDataStoragePolicyUtil.updateHisEventData(dtoList);
                } catch (Exception e) {
                    log.error(e.toString());

                    log.error("事件 存入hisData报错：{}", e.getMessage());
                }
            });
            redisThreadPool.submit(() -> {
                try {
                    iRtDataService.updateHeartData(dtoList);
                } catch (Exception e) {
                    log.error(e.toString());

                    log.error("属性 数据存入redis报错：{}", e.getMessage());
                }

            });
        }
    }


    @KafkaListener(topicPattern = Channels.PROPERTY_SET_REPLY_CHANNEL + "-.*", concurrency = "1")
    public void recvPropertySetReply(List<ConsumerRecord<String, String>> records) {
        List<XiotDevPropertyDto> dtoList = records.stream()
                .map(e -> gson.fromJson(e.value(), XiotDevPropertyDto.class))
                .filter(e -> e.getType() != null && e.getType().equals(Message.Type.MODEL_PROPERTY_SET_REPLY.name()))
                .collect(Collectors.toList());
        log.info("设备属性反控上报");
        try {
            //存入redis
            iRtDataService.updateRtData(dtoList);
        } catch (Exception e) {
            log.error(e.toString());

            log.error("存入redis报错：{}", e.getMessage());
        }
        try {
            //存入 hisdata
            iHisDataStoragePolicyUtil.updateHisPropertyData(dtoList);
        } catch (Exception e) {
            log.error(e.toString());

            log.error("属性 存入hisData报错：{}", e.getMessage());
        }
    }

    public List<XiotDevPropertyDto> updateRtDataCheck(List<XiotDevPropertyDto> dataList) {
        List<XiotDevPropertyDto> list = new ArrayList<>();
        for (XiotDevPropertyDto propertyDto : dataList) {
            //实时数据key前缀
            String realDataPrefix = XiotDevConstant.getRedisDevicePropData(propertyDto.getTenantId(), propertyDto.getProductNo(), propertyDto.getDeviceNo()) + ":";
            for (Map.Entry<String, Object> e : propertyDto.getProperties().entrySet()) {
                String k = e.getKey();
                Object v = e.getValue();
                String realData = v.toString();
                String realDataKey = realDataPrefix + k;
                if (k.equals("DataTime")) {
                    String o = redisTemplate.opsForValue().get(realDataKey);
                    if (o != null) {
                        String[] split = o.split(":");
                        long oldTime = Long.parseLong(split[0]);
                        long newTime = Long.parseLong(v.toString());
                        if (oldTime < newTime) {
                            list.add(propertyDto);
                        }
                    }
                }
            }
        }
        return list;
    }
}
