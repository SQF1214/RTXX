package com.goodyear.xiot.alarm.srv.job;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.constant.AlarmConfigurationType;
import com.goodyear.xiot.alarm.api.model.constant.AlarmMailTemplateEnum;
import com.goodyear.xiot.alarm.api.model.constant.AlarmOperateType;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.models.CollectFaultsModel;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.device.api.model.dto.EquipmentConfigurationDto;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricsQuery;
import com.goodyear.xiot.device.api.model.dto.es.VibrationData;
import com.goodyear.xiot.device.api.model.dto.es.VibrationMetricsQuery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@Configuration      //1.主要用于标记配置类，兼备Component的效果。
@EnableScheduling   // 2.开启定时任务
/**
 * 振动报警任务
 */
public class AlarmVibrationJob {

    @Resource
    AlarmConfigurationService alarmConfigurationService;
    @Resource
    AlarmConfigurationDetailsService alarmConfigurationDetailsService;
    @Resource
    AlarmLogService alarmLogService;
    @Resource
    AlarmLogDetailsService alarmLogDetailsService;
    @Resource
    DevRpcClient devRpcClient;
    @Resource
    AlarmControlMapper alarmControlMapper;
    @Autowired // NOSONAR
    private StringRedisTemplate redisTemplate;

    private static final String REDIS_KEY_PREFIX_ALARM_VIBRATION = "vibrationAlarm:active:";
    private static final String REDIS_KEY_PREFIX_ALARM_VIBRATION_LAST_TIME = "vibrationAlarm:lastTime";

    //直接指定时间间隔，例如：10000：10秒
    @Scheduled(fixedRate = 60000)
    private void alarmDetection() {
        log.info("AlarmVibrationJob-开始");
        long startTimeLong = System.nanoTime();

        //获取已激活的告警配置列表(振动)
        List<AlarmConfiguration> alarmConfigurationList = alarmConfigurationService.list(
                new LambdaQueryWrapper<AlarmConfiguration>()
                        .eq(AlarmConfiguration::getIsEnabled, true)
                        .in(AlarmConfiguration::getType, AlarmConfigurationType.vibration.getCode()));


        //逐条处理
        for (AlarmConfiguration alarmConfiguration : alarmConfigurationList) {
            try {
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

                //获取报警配置详情
                List<AlarmConfigurationDetails> alarmConfigurationDetailsList = alarmConfigurationDetailsService.list(
                        new LambdaQueryWrapper<AlarmConfigurationDetails>()
                                .eq(AlarmConfigurationDetails::getAlarmConId, alarmConfiguration.getAlarmConId()));
                alarmConfiguration.setAlarmConfigurationDetailsList(alarmConfigurationDetailsList);

                Date nowDate = new Date();
                String lastTimestr = redisTemplate.opsForValue().get(REDIS_KEY_PREFIX_ALARM_VIBRATION_LAST_TIME + alarmConfiguration.getAlarmConId());
                Long lastTime = null;
                if(null != lastTimestr && !lastTimestr.isEmpty()){
                    lastTime = Long.valueOf(lastTimestr);
                }else {
                    lastTime = getTimeMinutesAgo(new Date(), 60).toInstant().toEpochMilli();
                }

                //如果最近停机模式关闭时间比lastTime靠后，则lastTime等于最近停机模式关闭时间
                if (null!=lastFalseTime && new Date(lastTime).before(lastFalseTime)) {
                    lastTime = lastFalseTime.toInstant().toEpochMilli();
                }

                VibrationMetricsQuery vibrationMetricsQuery = new VibrationMetricsQuery();
                vibrationMetricsQuery.setChannel(alarmConfigurationDetailsList.get(0).getDataPointId());
                vibrationMetricsQuery.setSize(1000);
                vibrationMetricsQuery.setFromTime(new Date(lastTime));
                vibrationMetricsQuery.setToTime(nowDate);
                vibrationMetricsQuery.setOrderBy("DateTime");
                vibrationMetricsQuery.setOrder("asc");

                List<VibrationData> vibrationDataList = devRpcClient.queryVibrationMetrics("ext3_vibration", vibrationMetricsQuery);
                log.info("采集点:{}", alarmConfigurationDetailsList.get(0).getDataPointId());
                log.info("lastTime:{}", new Date(lastTime));
                log.info("vibrationMetricsQuery:{}", JSON.toJSONString(vibrationMetricsQuery));
                log.info("vibrationDataList:{}", JSON.toJSONString(vibrationDataList));

                if(null != vibrationDataList && !vibrationDataList.isEmpty()){
                    lastTime = vibrationDataList.get(vibrationDataList.size()-1).getTimestamp();
                    //更新lastTime
                    redisTemplate.opsForValue().set(REDIS_KEY_PREFIX_ALARM_VIBRATION_LAST_TIME + alarmConfiguration.getAlarmConId(), lastTime.toString());

                    for(VibrationData vibrationData : vibrationDataList){
                        String key = alarmConfiguration.getAlarmConId() + vibrationData.getResult1() + vibrationData.getResult2();
                        if(null == redisTemplate.opsForValue().get(REDIS_KEY_PREFIX_ALARM_VIBRATION + key)){
                            //报警记录
                            AlarmLog alarmLog = new AlarmLog();
                            alarmLog.setAlarmConId(alarmConfiguration.getAlarmConId());
                            alarmLog.setStatus(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);

                            //报警等级
                            String alarmLevel = "1";
                            if(vibrationData.getResult3() > vibrationData.getAlarm2()){
                                alarmLevel = "2";
                            }
                            alarmLog.setLevel(alarmLevel);

                            //报警数据
                            Map<String, String> map = new LinkedHashMap<>();
                            map.put("result1", vibrationData.getResult1());
                            map.put("result2", vibrationData.getResult2());
                            map.put("result3", vibrationData.getResult3().toString());
                            map.put("alarm1", vibrationData.getAlarm1().toString());
                            map.put("alarm2", vibrationData.getAlarm2().toString());
                            alarmLog.setAlarmData(JSON.toJSONString(map));

                            //时间
                            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
                            LocalDateTime createTime = LocalDateTime.parse(vibrationData.getDateTime(), formatter);
                            alarmLog.setCreateTime(createTime);

                            //生成报警
                            alarmLogService.save(alarmLog);
                            log.info("生成报警:{}", JSON.toJSONString(alarmLog));

                            //添加报警产生记录
                            AlarmLogDetails alarmLogDetails = new AlarmLogDetails();
                            alarmLogDetails.setAlarmLogId(alarmLog.getAlarmLogId());
                            alarmLogDetails.setOperate(String.valueOf(AlarmOperateType.CREATE.getCode()));
                            alarmLogDetails.setDescription(String.valueOf(AlarmOperateType.CREATE.getDescription()));
                            log.info("添加报警产生记录:{}", JSON.toJSONString(alarmLogDetails));
                            alarmLogDetailsService.addDetails(alarmLogDetails);

                            //记录报警记录标记，报警产生一段时间后，才能再次产生报警
                            redisTemplate.opsForValue().set(REDIS_KEY_PREFIX_ALARM_VIBRATION + key, "1", 8, TimeUnit.HOURS);
                        }
                    }
                }

            } catch (Exception e) {
                log.error(e.toString());
            }
        }

        long endTimeLong = System.nanoTime();
        long durationLong = endTimeLong - startTimeLong;
        log.info("AlarmVibrationJob-结束,执行时间: ({} ms)", String.format("%.3f", durationLong / 1_000_000.0));
    }

    public static Date getTimeMinutesAgo(Date inputDate, Integer m) {
        long thirtyMinutesInMillis = m * 60 * 1000L;
        return new Date(inputDate.getTime() - thirtyMinutesInMillis);
    }


    public static void main(String[] args) {
        Date date = new Date();
        System.out.println(date);

        Long timestamp = date.toInstant().toEpochMilli();
        System.out.println(timestamp);

        Date date2 = new Date(timestamp);
        System.out.println(date2);


        String dateTimeStr = "20251017160255";
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        LocalDateTime dateTime = LocalDateTime.parse(dateTimeStr, formatter);
        System.out.println(dateTime); // 输出: 2025-10-17T16:02:55
    }
}