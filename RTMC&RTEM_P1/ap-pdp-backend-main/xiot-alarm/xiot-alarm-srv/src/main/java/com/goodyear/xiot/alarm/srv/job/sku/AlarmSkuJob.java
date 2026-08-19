package com.goodyear.xiot.alarm.srv.job.sku;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.constant.AlarmConfigurationType;
import com.goodyear.xiot.alarm.api.model.constant.AlarmOperateType;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;

import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.job.sku.SkuClientService;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;

import com.goodyear.xiot.device.api.model.dto.EquipmentConfigurationDto;
import com.goodyear.xiot.device.api.model.dto.es.SkuAvgEnergyTableVo;
import com.goodyear.xiot.device.api.model.dto.es.SkuMetricData;
import com.goodyear.xiot.device.api.model.dto.es.SkuProcessedDataDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Slf4j
@Component
public class AlarmSkuJob {

    @Resource
    private AlarmLogService alarmLogService;
    @Resource
    private AlarmLogDetailsService alarmLogDetailsService;
    @Resource
    private AlarmConfigurationDetailsService alarmConfigurationDetailsService;
    @Resource
    private AlarmConfigurationService alarmConfigurationService;
    @Resource
    private SkuClientService skuClientService;
    @Autowired // NOSONAR
    private StringRedisTemplate redisTemplate;
    @Resource
    private DevRpcClient devRpcClient;
    @Resource
    AlarmControlMapper alarmControlMapper;

    private static final String REDIS_KEY_PREFIX_LAST_SKU = "skuAlarm:last_sku:";
    private static final String REDIS_KEY_PREFIX_ALARM_MAPPING = "skuAlarm:active:";

    /**
     * 定时任务：每2分钟执行一次，检查ES中新产生的数据
     * 该任务是整个报警检测流程的入口。它首先调用 `skuClientService` 从ES中查询最近活跃的设备组合（SKU+锅号），
     * 然后遍历这些组合，对每一个设备调用 `processSingleDevice` 方法进行处理。
     */
    @Scheduled(fixedRate=60000)
    public void detectAndProcessNewData() {
        log.info("AlarmSkuJob-开始");
        long startTimeLong = System.nanoTime();

        //获取已激活的sku报警配置列表
        List<AlarmConfiguration> alarmConfigurationList = alarmConfigurationService.list(
                new LambdaQueryWrapper<AlarmConfiguration>()
                        .eq(AlarmConfiguration::getIsEnabled, true)
                        .eq(AlarmConfiguration::getType, AlarmConfigurationType.sku.getCode()));

        for(AlarmConfiguration alarmConfiguration : alarmConfigurationList){
            //根据停机模式报警控制信息，判断是否继续
            //根据subPartI获取设备信息
            EquipmentConfigurationDto equipmentConfigurationDto = devRpcClient.getEquipmentBySubPartId(alarmConfiguration.getSubPartId());

            //停机模式最新关闭时间
            Date lastFalseTime = null;
            if(null != equipmentConfigurationDto){
                //获取报警控制信息
                AlarmControl alarmControl = alarmControlMapper.selectOne(new LambdaQueryWrapper<AlarmControl>()
                        .eq(AlarmControl::getEquipmentName, equipmentConfigurationDto.getEquipmentName()));

                if(null!=alarmControl && null!=alarmControl.getLastFalseTime()){
                    lastFalseTime = Date.from(alarmControl.getLastFalseTime().atZone(ZoneId.systemDefault()).toInstant());
                }

                if(null!=alarmControl && alarmControl.getStatus()){
                    log.info("当前设备<{}>为停机模式，不进行报警检测，报警配置信息为：{}",
                            equipmentConfigurationDto.getEquipmentName(),
                            JSON.toJSONString(alarmConfiguration));
                    continue;
                }
            }

            //判断是否有新的 SKU+锅 - 检查ES中最近活跃的设备组合
            List<SkuMetricData> skuMetricDataList = skuClientService.getActiveDeviceCombinations(alarmConfiguration.getAlarmConId(), lastFalseTime);

            if (skuMetricDataList.isEmpty()) {
                log.info("未发现新的活跃设备数据，跳过报警检测。");
                continue;
            }
            log.info("查询到活跃设备数据条数:{}", skuMetricDataList.size());
            log.info("查询到活跃设备数据:{}", JSON.toJSONString(skuMetricDataList));

            for (SkuMetricData skuMetricData : skuMetricDataList) {
                processSingleDevice(skuMetricData, alarmConfiguration);
            }
        }

        long endTimeLong = System.nanoTime();
        long durationLong = endTimeLong - startTimeLong;
        log.info("AlarmSkuJob-结束,执行时间: ({} ms)", String.format("%.3f", durationLong / 1_000_000.0));
    }

    /**
     * 逐条处理
     */
    private void processSingleDevice(SkuMetricData skuMetricData, AlarmConfiguration alarmConfiguration) {

        String currentSku = skuMetricData.getSku();
        String currentPotNumber = skuMetricData.getPotNumber();

        String previousSku = redisTemplate.opsForValue().get(REDIS_KEY_PREFIX_LAST_SKU);
        redisTemplate.opsForValue().set(REDIS_KEY_PREFIX_LAST_SKU, currentSku);


        BigDecimal currentEnergy = new BigDecimal(String.valueOf(skuMetricData.getEnergy()));
        Instant instant = Instant.ofEpochMilli(skuMetricData.getTimestamp());
        LocalDateTime latestDataTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
        log.info("找到最新数据:sku:{}|potNumber:{}|energy:{}|time:{}", currentSku, skuMetricData.getPotNumber(), currentEnergy, latestDataTime);

        //如果出现换SKU
        if (previousSku != null && !previousSku.equals(currentSku)) {
            log.info("锅号: {} 发生SKU变更，旧SKU: {}，新SKU: {}", currentPotNumber, previousSku, currentSku);
            handleSkuChange(previousSku, currentPotNumber, latestDataTime);
        }

        SkuAvgEnergyTableVo skuAvgEnergyTableOpt = devRpcClient.getSkuAvgEnergyBySku(currentSku);
        if (skuAvgEnergyTableOpt == null || skuAvgEnergyTableOpt.getEnergy() == null) {
            log.info("通过RPC未找到SKU: {} 的平均能耗数据，无法进行能耗对比。", currentSku);
            return;
        }
        BigDecimal avgEnergy = skuAvgEnergyTableOpt.getEnergy();
        log.info("找到平均能耗:|{}:{}", currentSku, avgEnergy);


        AlarmConfigurationDetails alarmConfigDetails = alarmConfigurationDetailsService.getOne(
                new LambdaQueryWrapper<AlarmConfigurationDetails>().eq(AlarmConfigurationDetails::getAlarmConId, alarmConfiguration.getAlarmConId())
        );
        if (alarmConfigDetails == null || alarmConfigDetails.getThreshold() == null) {
            log.info("未找到SKU: {} 的报警配置详情，无法进行能耗对比。", currentSku);
            return;
        }
        log.info("找到报警配置详情:{}", JSON.toJSONString(alarmConfigDetails));


        // 确保平均能耗不为零，避免除零错误
        if (avgEnergy.compareTo(BigDecimal.ZERO) == 0) {
            log.info("平均能耗为零，无法计算百分比阈值。");
            return;
        }

        // 计算能耗的百分比差异: (当前值 - 平均值) / 平均值
        BigDecimal percentageDifference = (currentEnergy.subtract(avgEnergy))
                .divide(avgEnergy, 4, BigDecimal.ROUND_HALF_UP);
        log.info("百分比差异:{}", percentageDifference);

        // 计算阈值的百分比: 阈值 * 100%
        BigDecimal threshold = new BigDecimal(alarmConfigDetails.getThreshold()).divide(new BigDecimal("100"), 4, BigDecimal.ROUND_HALF_UP);
        BigDecimal threshold2 = new BigDecimal(alarmConfigDetails.getThreshold2()).divide(new BigDecimal("100"), 4, BigDecimal.ROUND_HALF_UP);
        log.info("threshold:{}", threshold);
        log.info("threshold2:{}", threshold2);

        if(percentageDifference.compareTo(threshold2) > 0){
            log.info("超过严重报警阈值");
            handleExceedingThreshold(currentSku, currentPotNumber, currentEnergy, avgEnergy, threshold, alarmConfiguration, alarmConfigDetails, "2", latestDataTime);
        }else if(percentageDifference.compareTo(threshold) > 0){
            log.info("超过一般报警阈值");
            handleExceedingThreshold(currentSku, currentPotNumber, currentEnergy, avgEnergy, threshold, alarmConfiguration, alarmConfigDetails, "1", latestDataTime);
        }else {
            log.info("验证是否存在待恢复报警");
            handleBelowThreshold(currentSku, latestDataTime);
        }
    }

    /**
     * 处理能耗超过阈值的情况。
     */
    private void handleExceedingThreshold(String currentSku, String currentPotNumber, BigDecimal currentEnergy, BigDecimal avgEnergy,
                                          BigDecimal threshold, AlarmConfiguration alarmConfig, AlarmConfigurationDetails alarmConfigDetails,
                                          String level, LocalDateTime latestDataTime) {
        String activeAlarmId = redisTemplate.opsForValue().get(REDIS_KEY_PREFIX_ALARM_MAPPING + currentSku);

        //如果之前没有报警，生成一条报警
        //如果之前有报警，不产生新的报警
        if (activeAlarmId == null) {
            log.info("设备: {} 首次超过阈值，生成新报警。", currentSku);
            AlarmLog newAlarm = createAlarmLog(currentSku, currentPotNumber, currentEnergy, avgEnergy, alarmConfig, level, latestDataTime);
            createAlarm(newAlarm, currentSku);
        } else {
            log.info("设备: {} 持续超过阈值，无需重复生成报警。", currentSku);
        }
    }

    /**
     * 处理能耗未超过阈值的情况。
     */
    private void handleBelowThreshold(String sku, LocalDateTime latestDataTime) {
        String activeAlarmId = redisTemplate.opsForValue().get(REDIS_KEY_PREFIX_ALARM_MAPPING + sku);

        // 1.3.1、如果该设备存在报警，则将该报警设置为待关闭
        if (activeAlarmId != null) {
            log.info("设备: {} 能耗已恢复正常，将报警设置为待关闭。", sku);
            AlarmLog activeAlarm = alarmLogService.getById(Long.valueOf(activeAlarmId));

            if (activeAlarm != null) {
                //更新报警恢复时间
                activeAlarm.setRecoveryTime(latestDataTime);
                alarmLogService.updateById(activeAlarm);

                //添加报警恢复记录
                AlarmLogDetails newAlarmLogDetails = new AlarmLogDetails();
                newAlarmLogDetails.setAlarmLogId(activeAlarm.getAlarmLogId());
                newAlarmLogDetails.setOperate(String.valueOf(AlarmOperateType.RECOVER.getCode()));
                newAlarmLogDetails.setDescription(String.valueOf(AlarmOperateType.RECOVER.getDescription()));
                log.info("添加报警恢复记录:{}", JSON.toJSONString(newAlarmLogDetails));
                alarmLogDetailsService.addDetails(newAlarmLogDetails);

                redisTemplate.delete(REDIS_KEY_PREFIX_ALARM_MAPPING + sku);
            }
        }else {
            log.info("不存在待恢复报警");
        }
    }

    /**
     * 处理SKU变更的情况。
     */
    private void handleSkuChange(String previousSku, String potNumber, LocalDateTime latestDataTime) {
        String oldAlarmId = redisTemplate.opsForValue().get(REDIS_KEY_PREFIX_ALARM_MAPPING + previousSku);

        //如果换锅前的SKU 存在报警，则将该报警设置为关闭
        if (oldAlarmId != null) {
            log.info("旧SKU<>存在未恢复的报警，将旧的SKU报警设置为已恢复", previousSku);
            AlarmLog oldAlarm = alarmLogService.getById(Long.valueOf(oldAlarmId));
            if (oldAlarm != null) {
                //更新报警恢复时间
                oldAlarm.setRecoveryTime(latestDataTime);
                alarmLogService.updateById(oldAlarm);

                AlarmLogDetails newAlarmLogDetails = new AlarmLogDetails();
                newAlarmLogDetails.setAlarmLogId(oldAlarm.getAlarmLogId());
                newAlarmLogDetails.setOperate(String.valueOf(AlarmOperateType.RECOVER.getCode()));
                newAlarmLogDetails.setDescription(String.valueOf(AlarmOperateType.RECOVER.getDescription() + " SKU changed"));
                log.info("添加报警恢复记录:{}", JSON.toJSONString(newAlarmLogDetails));
                alarmLogDetailsService.addDetails(newAlarmLogDetails);
            }
            redisTemplate.delete(REDIS_KEY_PREFIX_ALARM_MAPPING + previousSku);
        }
    }

    /**
     * 创建报警
     */
    private void createAlarm(AlarmLog alarmLog, String sku) {
        alarmLogService.save(alarmLog);
        log.info("生成报警:{}", JSON.toJSONString(alarmLog));
        // 将新的报警ID存入Redis，并设置过期时间以防数据残留
        redisTemplate.opsForValue().set(REDIS_KEY_PREFIX_ALARM_MAPPING + sku, String.valueOf(alarmLog.getAlarmLogId()));

        AlarmLogDetails alarmLogDetails = new AlarmLogDetails();
        alarmLogDetails.setAlarmLogId(alarmLog.getAlarmLogId());
        alarmLogDetails.setOperate(String.valueOf(AlarmOperateType.CREATE.getCode()));
        alarmLogDetails.setDescription(String.valueOf(AlarmOperateType.CREATE.getDescription()));
        log.info("添加报警产生记录:{}", JSON.toJSONString(alarmLogDetails));
        alarmLogDetailsService.addDetails(alarmLogDetails);
    }

    /**
     * 辅助方法：创建并封装 AlarmLog 对象
     */
    private AlarmLog createAlarmLog(String sku, String potNumber, BigDecimal currentEnergy, BigDecimal avgEnergy,
                                    AlarmConfiguration alarmConfig, String level, LocalDateTime latestDataTime) {
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmConId(alarmConfig.getAlarmConId());
        alarmLog.setStatus(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);
        alarmLog.setLevel(level);
        alarmLog.setCreateTime(latestDataTime);
        Map<String, String> alarmDataMap = new LinkedHashMap<>();
        alarmDataMap.put("sku", sku);
        alarmDataMap.put("potNumber", potNumber);
        alarmDataMap.put("currentEnergy", currentEnergy.toPlainString());
        alarmDataMap.put("avgEnergy", String.valueOf(avgEnergy));
        alarmLog.setAlarmData(JSON.toJSONString(alarmDataMap));

        return alarmLog;
    }
}