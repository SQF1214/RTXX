package com.goodyear.xiot.alarm.srv.job.sku;


import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.dto.es.SkuMetricData;
import com.goodyear.xiot.device.api.model.dto.es.SkuMetricsQuery;
import com.goodyear.xiot.device.api.model.dto.es.SkuProcessedDataDTO;
import com.goodyear.xiot.device.api.service.IDevRcpEsApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SkuClientService {

    @Autowired // NOSONAR
    private IDevRcpEsApi devRcpEsApi; // 注入 Feign 客户端
    @Autowired // NOSONAR
    private StringRedisTemplate redisTemplate;

    // ES索引名称
    private static final String ES_INDEX_DEVICE_METRICS = "device_metrics_electricity_ms_sku";

    private static final String REDIS_KEY_PREFIX_ALARM_SKU_LAST_TIME = "skuAlarm:lastTime";
    /**
     * 从ES中查询最近一段时间内所有活跃的 SKU+锅号 组合。
     * 由于远程接口不支持聚合，这里通过查询最近1分钟内的数据，并在本地去重。
     *
     * @return 包含所有活跃组合的 Set<String>，格式为 "SKU:potNumber"。
     */
    public List<SkuMetricData> getActiveDeviceCombinations(Long alarmConId, Date lastTrueTime) {
        List<SkuMetricData> skuMetricDataList = new ArrayList<>();

        String lastTimestr = redisTemplate.opsForValue().get(REDIS_KEY_PREFIX_ALARM_SKU_LAST_TIME + alarmConId);
        Long lastTime = null;
        if(null != lastTimestr && !lastTimestr.isEmpty()){
            lastTime = Long.valueOf(lastTimestr);
        }else {
            lastTime = getTimeMinutesAgo(new Date(), 60).toInstant().toEpochMilli();
        }

        //如果最近停机模式关闭时间比lastTime靠后，则lastTime等于最近停机模式关闭时间
        if (null!=lastTrueTime && new Date(lastTime).before(lastTrueTime)) {
            lastTime = lastTrueTime.toInstant().toEpochMilli();
        }

        SkuMetricsQuery query = new SkuMetricsQuery();
        query.setFromTime(lastTime);
        Date nowDate = new Date();
        query.setToTime(nowDate.toInstant().toEpochMilli());
        query.setFrom(0);
        query.setSize(9000); // 假设足够大以获取所有活跃设备
        query.setOrderBy("timestamp");
        query.setOrder("ASC");

        log.info("查询条件FromTime:{}", lastTime);
        log.info("查询条件ToTime:{}", nowDate);

        R<List<SkuMetricData>> response = devRcpEsApi.querySkuMetrics(ES_INDEX_DEVICE_METRICS, query);

        if ("0000".equals(response.getCode()) && !response.getData().isEmpty()) {
            log.info("查询到SKU数据条数:{}", response.getData().size());
            log.info("查询到SKU数据:{}", JSON.toJSONString(response.getData()));
            lastTime = response.getData().get(response.getData().size()-1).getTimestamp();
            log.info("设置lastTime:{}", lastTime);
            redisTemplate.opsForValue().set(REDIS_KEY_PREFIX_ALARM_SKU_LAST_TIME + alarmConId, lastTime.toString());
            skuMetricDataList = response.getData();
        }// todo else 的情况是否处理下  lastTime
        log.error("查询ES活跃设备失败，错误码：{}", response.getCode());

        return skuMetricDataList;
    }

    /**
     * 查询指定SKU和锅号的最新能耗数据。
     *
     * @param sku 待查询的SKU
     * @param potNumber 待查询的锅号
     * @return 包含最新数据的Optional，如果未找到则为空。
     */
    public SkuProcessedDataDTO getLatestMetricDataBySkuAndPot(String sku, String potNumber) {
        SkuMetricsQuery query = new SkuMetricsQuery();
        query.setSku(sku);
        query.setPotNumber(potNumber);
        query.setFrom(0);
        query.setSize(1); // 只需要一条最新的数据
        query.setOrderBy("timestamp");
        query.setOrder("desc");

        R<List<SkuMetricData>> response = devRcpEsApi.querySkuMetrics(ES_INDEX_DEVICE_METRICS, query);

        if ("0000".equals(response.getCode()) && response.getData() != null && !response.getData().isEmpty()) {
            // 将 DeviceMetricData 转换为 SkuProcessedDataDTO
            SkuMetricData metricData = response.getData().get(0);
            SkuProcessedDataDTO dto = new SkuProcessedDataDTO();
            dto.setSku(metricData.getSku());
            dto.setPotNumber(metricData.getPotNumber());
            dto.setEnergy(metricData.getEnergy());
            dto.setTimestamp(metricData.getTimestamp());
            return dto;
        }
        log.error("查询SKU: {}，锅号: {} 的最新数据失败，错误码：{}", sku, potNumber, response.getCode());
        return null;
    }

    public static Date getTimeMinutesAgo(Date inputDate, Integer m) {
        long thirtyMinutesInMillis = m * 60 * 1000L;
        return new Date(inputDate.getTime() - thirtyMinutesInMillis);
    }
}