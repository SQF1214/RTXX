package com.goodyear.xiot.alarm.srv.job;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@Configuration      //1.主要用于标记配置类，兼备Component的效果。
@EnableScheduling   // 2.开启定时任务
/**
 * 报警检测任务
 */
public class AlarmDetectionJob {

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

    //直接指定时间间隔，例如：10000：10秒
    @Scheduled(fixedRate = 60000)
    private void alarmDetection() {
        log.info("AlarmDetectionJob-开始");
        long startTimeLong = System.nanoTime();

        Date nowDate = new Date();
        Date startTime = getTimeMinutesAgo(nowDate, 60);

        List<String> typeList = new ArrayList<>();
        typeList.add(AlarmConfigurationType.single.getCode());
        typeList.add(AlarmConfigurationType.difference.getCode());
        typeList.add(AlarmConfigurationType.voltage.getCode());
        typeList.add(AlarmConfigurationType.current.getCode());

        //获取已激活的告警配置列表(单值、差值、电压三相不平衡、电流三相不平衡)
        List<AlarmConfiguration> alarmConfigurationList = alarmConfigurationService.list(
                new LambdaQueryWrapper<AlarmConfiguration>()
                        .eq(AlarmConfiguration::getIsEnabled, true)
                        .in(AlarmConfiguration::getType, typeList));

        List<String> statusList = new ArrayList<>();
        statusList.add(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);
        statusList.add(AlarmBizConstant.ALARM_CONFIRMED_GTY_YES);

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

                //判断该报警配置下 是否存在还未关闭的报警，如果有,则不产生报警
                List<AlarmLog> alarmLogList = alarmLogService.list(new LambdaQueryWrapper<AlarmLog>()
                        .eq(AlarmLog::getAlarmConId, alarmConfiguration.getAlarmConId())
                        .in(AlarmLog::getStatus, statusList));

                Boolean upgrade = false;
                AlarmLog alarmLogLast = null;
                if (null != alarmLogList && !alarmLogList.isEmpty()) {
                    alarmLogLast = alarmLogList.get(0);
                    if (alarmConfiguration.getIsMultilevel() && alarmLogLast.getLevel().equals("1")) {
                        log.info("AlarmDetectionJob-已存在未关闭一般报警，不产生新报警，检查是否报警升级：{}", JSON.toJSONString(alarmLogList));
                        upgrade = true;
                    } else {
                        log.info("AlarmDetectionJob-已存在未关闭的严重报警，不产生新报警：{}", JSON.toJSONString(alarmLogList));
                        continue;
                    }
                }

                //startTime
                List<String> statusList2 = new ArrayList<>();
                statusList2.add(AlarmBizConstant.ALARM_CLOSE_NO);
                statusList2.add(AlarmBizConstant.ALARM_CLOSE_YES);
                List<AlarmLog> alarmLogLastClose = alarmLogService.list(new LambdaQueryWrapper<AlarmLog>()//todo 优化 取一条
                        .eq(AlarmLog::getAlarmConId, alarmConfiguration.getAlarmConId())
                        .in(AlarmLog::getStatus, statusList2)
                        .orderByDesc(AlarmLog::getRecoveryTime));

                LocalDateTime lastRecoveryTime = null;
                if (!alarmLogLastClose.isEmpty()) {
                    lastRecoveryTime = alarmLogLastClose.get(0).getRecoveryTime();
                }

                //如果最近次报警恢复时间比startTime靠后，则startTime等于最近次报警恢复时间
                if (null != lastRecoveryTime) {
                    Date lastRecoveryDate = Date.from(lastRecoveryTime.atZone(ZoneId.systemDefault()).toInstant());
                    if (startTime.before(lastRecoveryDate)) {
                        startTime = lastRecoveryDate;
                    }
                }

                //如果最近停机模式关闭时间比startTime靠后，则startTime等于最近停机模式关闭时间
                if (null!=lastFalseTime && startTime.before(lastFalseTime)) {
                    startTime = lastFalseTime;
                }

                //获取报警配置详情
                List<AlarmConfigurationDetails> alarmConfigurationDetailsList = alarmConfigurationDetailsService.list(
                        new LambdaQueryWrapper<AlarmConfigurationDetails>()
                                .eq(AlarmConfigurationDetails::getAlarmConId, alarmConfiguration.getAlarmConId()));
                alarmConfiguration.setAlarmConfigurationDetailsList(alarmConfigurationDetailsList);

                DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
                deviceMetricsQuery.setSortAscending(true);
                deviceMetricsQuery.setPageSize(1000);
                deviceMetricsQuery.setStartTime(startTime);
                deviceMetricsQuery.setEndTime(nowDate);

                //报警记录
                AlarmLog alarmLog = null;
                //根据类型做不同处理，判断是否触发报警
                switch (AlarmConfigurationType.fromCode(alarmConfiguration.getType())) {//类型 011：单值，021：差值，031：电压三项不平衡，032：电流三项不平衡，041：采集故障 051：多级
                    case single://单值
                        alarmLog = handleSingle(deviceMetricsQuery, alarmConfiguration, alarmLogLast, upgrade);
                        break;

                    case difference://差值
                        alarmLog = handleDifference(deviceMetricsQuery, alarmConfiguration, alarmLogLast, upgrade);
                        break;

                    case voltage://电压三项不平衡
                        alarmLog = handleVoltage(deviceMetricsQuery, alarmConfiguration, alarmLogLast, upgrade);
                        break;

                    case current://电流三项不平衡
                        alarmLog = handleCurrent(deviceMetricsQuery, alarmConfiguration, alarmLogLast, upgrade);
                        break;

                    case collection://采集故障
                        alarmLog = handleCollection(deviceMetricsQuery, alarmConfiguration, alarmLogLast, upgrade);
                        break;
                }

                //如果alarmLog不为null，则产生报警
                if(null != alarmLog){
                    alarmLog.setAlarmConId(alarmConfiguration.getAlarmConId());
                    alarmLog.setStatus(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);
                    createAlarm(alarmLog);
                }
            } catch (Exception e) {
                log.error(e.toString());
            }
        }

        long endTimeLong = System.nanoTime();
        long durationLong = endTimeLong - startTimeLong;
        log.info("AlarmDetectionJob-结束,执行时间: ({} ms)", String.format("%.3f", durationLong / 1_000_000.0));
    }

    /**
     * 处理单值
     * @param deviceMetricsQuery
     * @param alarmConfiguration
     * @param alarmLogLast
     * @param upgrade
     * @return
     */
    private AlarmLog handleSingle(DeviceMetricsQuery deviceMetricsQuery, AlarmConfiguration alarmConfiguration, AlarmLog alarmLogLast, Boolean upgrade){
        AlarmLog alarmLog = null;

        //获取第一个采集点的数据
        String dataPointId011_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
        deviceMetricsQuery.setMetric(dataPointId011_1);
        String index011 = getIndex(dataPointId011_1);
        String businessType = getBusinessType(dataPointId011_1);

        List<DeviceMetricData> list011_1 = devRpcClient.queryDeviceMetrics(index011, deviceMetricsQuery);
        AlarmConfigurationDetails details011_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0);

        Boolean convergence = false;
        if(null != alarmConfiguration.getConvergenceDuration()
                && !alarmConfiguration.getConvergenceDuration().isEmpty()
                && Integer.valueOf(alarmConfiguration.getConvergenceDuration()) > 0){
            convergence = true;
        }
        TreeMap<Date, String> convergenceMap = new TreeMap<>();

        String alarmLevel = "1";

        String trend011 = details011_1.getTrend();
        if ("out".equals(trend011)) {

            for (int i = 0; i < list011_1.size(); i++) {
                String dataPointValue011_1 = list011_1.get(i).getValue();
                Float value011 = Float.valueOf(dataPointValue011_1);

                Map<String, String> map051 = new HashMap<>();
                map051.put(dataPointId011_1, dataPointValue011_1);
                String alarmData = JSON.toJSONString(map051);

                if (alarmConfiguration.getIsMultilevel()) {//如果是多级

                    String[] ss2 = details011_1.getThreshold2().split("-");
                    Float threshold2_1 = Float.valueOf(ss2[0]);
                    Float threshold2_2 = Float.valueOf(ss2[1]);
                    if (compareValue(value011, "<", threshold2_1) || compareValue(value011, ">", threshold2_2)) {
                        if (null != upgrade && upgrade && !convergence) {
                            handleUpgrade(alarmLogLast, alarmConfiguration, list011_1.get(i).getDateTime(), businessType);
                            break;
                        }

                        alarmLevel = "2";
                        alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                        if(null != alarmLog){
                            return alarmLog;
                        }
                    }

                    if (null != upgrade && upgrade) {
                        continue;
                    }
                    String[] ss = details011_1.getThreshold().split("-");
                    Float threshold1_1 = Float.valueOf(ss[0]);
                    Float threshold1_2 = Float.valueOf(ss[1]);
                    if (compareValue(value011, "<", threshold1_1) || compareValue(value011, ">", threshold1_2)) {
                        alarmLevel = "1";
                        alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                        if(null != alarmLog){
                            return alarmLog;
                        }
                    }

                } else {//如果不是多级，则根据报警级别判断
                    if (null != upgrade && upgrade) {
                        break;
                    }

                    if (alarmConfiguration.getLevel().equals("2")) {
                        String[] ss2 = details011_1.getThreshold2().split("-");
                        Float threshold2_1 = Float.valueOf(ss2[0]);
                        Float threshold2_2 = Float.valueOf(ss2[1]);
                        if (compareValue(value011, "<", threshold2_1) || compareValue(value011, ">", threshold2_2)) {
                            alarmLevel = "2";
                            alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                            if(null != alarmLog){
                                return alarmLog;
                            }
                        }
                    }

                    if (alarmConfiguration.getLevel().equals("1")) {
                        String[] ss = details011_1.getThreshold().split("-");
                        Float threshold1_1 = Float.valueOf(ss[0]);
                        Float threshold1_2 = Float.valueOf(ss[1]);
                        if (compareValue(value011, "<", threshold1_1) || compareValue(value011, ">", threshold1_2)) {
                            alarmLevel = "1";
                            alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                            if(null != alarmLog){
                                return alarmLog;
                            }
                        }
                    }
                }
            }

        } else if ("in".equals(trend011)) {

            for (int i = 0; i < list011_1.size(); i++) {
                String dataPointValue011_1 = list011_1.get(i).getValue();
                Float value011 = Float.valueOf(dataPointValue011_1);

                Map<String, String> map051 = new HashMap<>();
                map051.put(dataPointId011_1, dataPointValue011_1);
                String alarmData = JSON.toJSONString(map051);

                if (alarmConfiguration.getIsMultilevel()) {//如果是多级

                    String[] ss2 = details011_1.getThreshold2().split("-");
                    Float threshold2_1 = Float.valueOf(ss2[0]);
                    Float threshold2_2 = Float.valueOf(ss2[1]);
                    if (compareValue(value011, ">", threshold2_1) || compareValue(value011, "<", threshold2_2)) {
                        if (null != upgrade && upgrade && !convergence) {
                            handleUpgrade(alarmLogLast, alarmConfiguration, list011_1.get(i).getDateTime(), businessType);
                            break;
                        }

                        alarmLevel = "2";
                        alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                        if(null != alarmLog){
                            return alarmLog;
                        }
                    }

                    if (null != upgrade && upgrade) {
                        continue;
                    }
                    String[] ss = details011_1.getThreshold().split("-");
                    Float threshold1_1 = Float.valueOf(ss[0]);
                    Float threshold1_2 = Float.valueOf(ss[1]);
                    if (compareValue(value011, ">", threshold1_1) || compareValue(value011, "<", threshold1_2)) {
                        alarmLevel = "1";
                        alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                        if(null != alarmLog){
                            return alarmLog;
                        }
                    }

                } else {//如果不是多级，则根据报警级别判断
                    if (null != upgrade && upgrade) {
                        break;
                    }

                    if (alarmConfiguration.getLevel().equals("2")) {
                        String[] ss2 = details011_1.getThreshold2().split("-");
                        Float threshold2_1 = Float.valueOf(ss2[0]);
                        Float threshold2_2 = Float.valueOf(ss2[1]);
                        if (compareValue(value011, ">", threshold2_1) || compareValue(value011, "<", threshold2_2)) {
                            alarmLevel = "2";
                            alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                            if(null != alarmLog){
                                return alarmLog;
                            }
                        }
                    }

                    if (alarmConfiguration.getLevel().equals("1")) {
                        String[] ss = details011_1.getThreshold().split("-");
                        Float threshold1_1 = Float.valueOf(ss[0]);
                        Float threshold1_2 = Float.valueOf(ss[1]);
                        if (compareValue(value011, ">", threshold1_1) || compareValue(value011, "<", threshold1_2)) {
                            alarmLevel = "1";
                            alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                            if(null != alarmLog){
                                return alarmLog;
                            }
                        }
                    }
                }
            }
        } else {

            for (int i = 0; i < list011_1.size(); i++) {

                String dataPointValue011_1 = list011_1.get(i).getValue();
                Float value011 = Float.valueOf(dataPointValue011_1);

                Map<String, String> map051 = new HashMap<>();
                map051.put(dataPointId011_1, dataPointValue011_1);
                String alarmData = JSON.toJSONString(map051);

                if (alarmConfiguration.getIsMultilevel()) {//如果是多级
                    Float threshold2 = Float.valueOf(details011_1.getThreshold2());
                    if (compareValue(value011, trend011, threshold2)) {
                        if (null != upgrade && upgrade && !convergence) {
                            handleUpgrade(alarmLogLast, alarmConfiguration, list011_1.get(i).getDateTime(), businessType);
                            break;
                        }

                        alarmLevel = "2";
                        alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                        if(null != alarmLog){
                            return alarmLog;
                        }
                    }

                    if (null != upgrade && upgrade) {
                        continue;
                    }
                    Float threshold = Float.valueOf(details011_1.getThreshold());
                    if (compareValue(value011, trend011, threshold)) {
                        alarmLevel = "1";
                        alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                        if(null != alarmLog){
                            return alarmLog;
                        }
                    }

                } else {//如果不是多级，则根据报警级别判断
                    if (null != upgrade && upgrade) {
                        break;
                    }

                    if (alarmConfiguration.getLevel().equals("2")) {
                        Float threshold2 = Float.valueOf(details011_1.getThreshold2());
                        if (compareValue(value011, trend011, threshold2)) {
                            alarmLevel = "2";
                            alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                            if(null != alarmLog){
                                return alarmLog;
                            }
                        }
                    }

                    if (alarmConfiguration.getLevel().equals("1")) {
                        Float threshold = Float.valueOf(details011_1.getThreshold());
                        if (compareValue(value011, trend011, threshold)) {
                            alarmLevel = "1";
                            alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, list011_1.get(i).getDateTime(), alarmData);
                            if(null != alarmLog){
                                return alarmLog;
                            }
                        }
                    }
                }
            }
        }

        if(upgrade){
            //带报警收敛的报警，这里暂不进行黄升红操作
        }else{
            if(convergence){//判断设置了报警收敛时，是否产生报警记录
                Map.Entry<Date, String> result = getLastOverflowElement(convergenceMap, Integer.valueOf(alarmConfiguration.getConvergenceDuration()),
                        Integer.valueOf(alarmConfiguration.getConvergenceCount()));
                if(null != result){
                    String resultValue = result.getValue();
                    alarmLog = new AlarmLog();
                    alarmLog.setLevel(resultValue.split("_")[0]);
                    LocalDateTime localDateTime = result.getKey().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime();
                    alarmLog.setCreateTime(localDateTime);
                    alarmLog.setAlarmData(resultValue.split("_")[1]);
                }
            }
        }

        return alarmLog;
    }

    /**
     * 处理差值
     * @param deviceMetricsQuery
     * @param alarmConfiguration
     * @param alarmLogLast
     * @param upgrade
     * @return
     */
    private AlarmLog handleDifference(DeviceMetricsQuery deviceMetricsQuery, AlarmConfiguration alarmConfiguration, AlarmLog alarmLogLast, Boolean upgrade){
        AlarmLog alarmLog = null;

        //获取第一个采集点的数据
        String dataPointId021_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
        log.info("dataPointId021_1:{}", dataPointId021_1);
        deviceMetricsQuery.setMetric(dataPointId021_1);
        String index021 = getIndex(dataPointId021_1);
        String businessType = getBusinessType(dataPointId021_1);

        List<DeviceMetricData> deviceMetricDataList1 = devRpcClient.queryDeviceMetrics(index021, deviceMetricsQuery);

        log.info("查询条件:{}", JSON.toJSONString(deviceMetricsQuery));
        log.info("deviceMetricDataList1_size:{}", deviceMetricDataList1.size());
        log.info("deviceMetricDataList1_start:{}", deviceMetricDataList1.get(0).getDateTime());
        log.info("deviceMetricDataList1_end:{}", deviceMetricDataList1.get(deviceMetricDataList1.size()-1).getDateTime());


        //获取第二个采集点的数据
        String dataPointId021_2 = alarmConfiguration.getAlarmConfigurationDetailsList().get(1).getDataPointId();
        log.info("dataPointId021_2:{}", dataPointId021_2);
        deviceMetricsQuery.setMetric(dataPointId021_2);
        List<DeviceMetricData> deviceMetricDataList2 = devRpcClient.queryDeviceMetrics(index021, deviceMetricsQuery);

        log.info("查询条件:{}", JSON.toJSONString(deviceMetricsQuery));
        log.info("deviceMetricDataList2_size:{}", deviceMetricDataList2.size());
        log.info("deviceMetricDataList2_start:{}", deviceMetricDataList2.get(0).getDateTime());
        log.info("deviceMetricDataList2_end:{}", deviceMetricDataList2.get(deviceMetricDataList2.size()-1).getDateTime());

        Boolean convergence = false;
        if(null != alarmConfiguration.getConvergenceDuration()
                && !alarmConfiguration.getConvergenceDuration().isEmpty()
                && Integer.valueOf(alarmConfiguration.getConvergenceDuration()) > 0){
            convergence = true;
        }
        TreeMap<Date, String> convergenceMap = new TreeMap<>();

        String alarmLevel = "1";

        int size = Math.min(deviceMetricDataList1.size(), deviceMetricDataList2.size());
        String trend021 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getTrend();
        for (int i = 0; i < size; i++) {

            DeviceMetricData data1 = deviceMetricDataList1.get(i);
            String dataPointValue021_1 = deviceMetricDataList1.get(i).getValue();

            DeviceMetricData data2 = findClosestMatch(data1, deviceMetricDataList2);
            if(null == data2){
                log.info("未匹配到data2，data1:{}", JSON.toJSONString(data1));
                continue;//没找到匹配的data2，跳过本次循环
            }
            String dataPointValue021_2 = data2.getValue();
            Float abs = Math.abs(Float.valueOf(dataPointValue021_1) - Float.valueOf(dataPointValue021_2));

            Map<String, String> map021 = new HashMap<>();
            map021.put(dataPointId021_1, dataPointValue021_1);
            map021.put(dataPointId021_2, dataPointValue021_2);
            String alarmData = JSON.toJSONString(map021);

            if (alarmConfiguration.getIsMultilevel()) {//如果是多级
                Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                if (compareValue(abs, trend021, threshold2)) {//严重报警阈值
                    if (null != upgrade && upgrade && !convergence) {
                        handleUpgrade(alarmLogLast, alarmConfiguration, deviceMetricDataList1.get(i).getDateTime(), businessType);
                        break;
                    }

                    alarmLevel = "2";
                    alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, deviceMetricDataList1.get(i).getDateTime(), alarmData);
                    if(null != alarmLog){
                        return alarmLog;
                    }
                }

                if (null != upgrade && upgrade) {
                    continue;
                }
                Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                if (compareValue(abs, trend021, threshold)) {//一般报警阈值
                    alarmLevel = "1";
                    alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, deviceMetricDataList1.get(i).getDateTime(), alarmData);
                    if(null != alarmLog){
                        return alarmLog;
                    }
                }
            } else {//如果不是多级，则根据报警级别判断
                if (null != upgrade && upgrade) {
                    break;
                }

                if (alarmConfiguration.getLevel().equals("2")) {
                    Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                    if (compareValue(abs, trend021, threshold2)) {//严重报警阈值
                        alarmLevel = "2";
                        alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, deviceMetricDataList1.get(i).getDateTime(), alarmData);
                        if(null != alarmLog){
                            return alarmLog;
                        }
                    }
                }

                if (alarmConfiguration.getLevel().equals("1")) {
                    Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                    if (compareValue(abs, trend021, threshold)) {//一般报警阈值
                        alarmLevel = "1";
                        alarmLog = handleTrigger(convergence, convergenceMap, alarmLevel, deviceMetricDataList1.get(i).getDateTime(), alarmData);
                        if(null != alarmLog){
                            return alarmLog;
                        }
                    }
                }
            }
        }


        if(upgrade){
            //带报警收敛的报警，这里暂不进行黄升红操作
        }else{
            if(convergence){//判断设置了报警收敛时，是否产生报警记录
                Map.Entry<Date, String> result = getLastOverflowElement(convergenceMap, Integer.valueOf(alarmConfiguration.getConvergenceDuration()),
                        Integer.valueOf(alarmConfiguration.getConvergenceCount()));
                if(null != result){
                    String resultValue = result.getValue();
                    alarmLog = new AlarmLog();
                    alarmLog.setLevel(resultValue.split("_")[0]);
                    LocalDateTime localDateTime = result.getKey().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime();
                    alarmLog.setCreateTime(localDateTime);
                    alarmLog.setAlarmData(resultValue.split("_")[1]);
                }
            }
        }

        return alarmLog;
    }

    /**
     * 处理电压三相不平衡
     * @param deviceMetricsQuery
     * @param alarmConfiguration
     * @param alarmLogLast
     * @param upgrade
     * @return
     */
    private AlarmLog handleVoltage(DeviceMetricsQuery deviceMetricsQuery, AlarmConfiguration alarmConfiguration, AlarmLog alarmLogLast, Boolean upgrade){
        AlarmLog alarmLog = null;

        //获取第一个采集点的数据
        String dataPointId031_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
        Float baseLine = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getBaseLine());
        deviceMetricsQuery.setMetric(dataPointId031_1);
        String index031 = getIndex(dataPointId031_1);
        String businessType = getBusinessType(dataPointId031_1);

        List<DeviceMetricData> list031_1 = devRpcClient.queryDeviceMetrics(index031, deviceMetricsQuery);

        //获取第二个采集点的数据
        String dataPointId031_2 = alarmConfiguration.getAlarmConfigurationDetailsList().get(1).getDataPointId();
        deviceMetricsQuery.setMetric(dataPointId031_2);
        List<DeviceMetricData> list031_2 = devRpcClient.queryDeviceMetrics(index031, deviceMetricsQuery);
        //获取第三个采集点的数据
        String dataPointId031_3 = alarmConfiguration.getAlarmConfigurationDetailsList().get(2).getDataPointId();
        deviceMetricsQuery.setMetric(dataPointId031_3);
        List<DeviceMetricData> list031_3 = devRpcClient.queryDeviceMetrics(index031, deviceMetricsQuery);

        String trend031 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getTrend();
        for (int i = 0; i < list031_1.size(); i++) {
            String dataPointValue031_1 = list031_1.get(i).getValue();
            String dataPointValue031_2 = list031_2.get(i).getValue();
            String dataPointValue031_3 = list031_3.get(i).getValue();
            Float dataPointValueFloat031_1 = Float.valueOf(dataPointValue031_1);
            Float dataPointValueFloat031_2 = Float.valueOf(dataPointValue031_2);
            Float dataPointValueFloat031_3 = Float.valueOf(dataPointValue031_3);
            //如果同时为0，跳过本次循环（跟业务确定的）
            if (dataPointValueFloat031_1 == 0 && dataPointValueFloat031_2 == 0 && dataPointValueFloat031_3 == 0) {
                //log.info("三相电压同时为零，不触发报警");
                continue;
            }

            Float f1 = Math.abs(dataPointValueFloat031_1 - baseLine) / baseLine;
            Float f2 = Math.abs(dataPointValueFloat031_2 - baseLine) / baseLine;
            Float f3 = Math.abs(dataPointValueFloat031_3 - baseLine) / baseLine;

            if (alarmConfiguration.getIsMultilevel()) {//如果是多级
                Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                if (compareValue(f1, trend031, threshold2) || compareValue(f2, trend031, threshold2) || compareValue(f3, trend031, threshold2)) {
                    if (null != upgrade && upgrade) {
                        handleUpgrade(alarmLogLast, alarmConfiguration, list031_1.get(i).getDateTime(), businessType);
                        break;
                    }

                    alarmLog = new AlarmLog();
                    alarmLog.setLevel("2");
                    LocalDateTime localDateTime = list031_1.get(i).getDateTime().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime();
                    alarmLog.setCreateTime(localDateTime);

                    Map<String, String> map031 = new HashMap<>();
                    map031.put(dataPointId031_1, dataPointValue031_1);
                    map031.put(dataPointId031_2, dataPointValue031_2);
                    map031.put(dataPointId031_3, dataPointValue031_3);
                    alarmLog.setAlarmData(JSON.toJSONString(map031));

                    return alarmLog;
                }

                if (null != upgrade && upgrade) {
                    continue;
                }
                Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                if (compareValue(f1, trend031, threshold) || compareValue(f2, trend031, threshold) || compareValue(f3, trend031, threshold)) {
                    alarmLog = new AlarmLog();
                    alarmLog.setLevel("1");
                    LocalDateTime localDateTime = list031_1.get(i).getDateTime().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime();
                    alarmLog.setCreateTime(localDateTime);

                    Map<String, String> map031 = new HashMap<>();
                    map031.put(dataPointId031_1, dataPointValue031_1);
                    map031.put(dataPointId031_2, dataPointValue031_2);
                    map031.put(dataPointId031_3, dataPointValue031_3);
                    alarmLog.setAlarmData(JSON.toJSONString(map031));

                    return alarmLog;
                }
            } else {//如果不是多级，则根据报警级别判断
                if (null != upgrade && upgrade) {
                    break;
                }

                if (alarmConfiguration.getLevel().equals("2")) {
                    Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                    if (compareValue(f1, trend031, threshold2) || compareValue(f2, trend031, threshold2) || compareValue(f3, trend031, threshold2)) {
                        alarmLog = new AlarmLog();
                        alarmLog.setLevel("2");
                        LocalDateTime localDateTime = list031_1.get(i).getDateTime().toInstant()
                                .atZone(ZoneId.systemDefault())
                                .toLocalDateTime();
                        alarmLog.setCreateTime(localDateTime);

                        Map<String, String> map031 = new HashMap<>();
                        map031.put(dataPointId031_1, dataPointValue031_1);
                        map031.put(dataPointId031_2, dataPointValue031_2);
                        map031.put(dataPointId031_3, dataPointValue031_3);
                        alarmLog.setAlarmData(JSON.toJSONString(map031));

                        return alarmLog;
                    }
                }
                if (alarmConfiguration.getLevel().equals("1")) {
                    Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                    if (compareValue(f1, trend031, threshold) || compareValue(f2, trend031, threshold) || compareValue(f3, trend031, threshold)) {
                        alarmLog = new AlarmLog();
                        alarmLog.setLevel("1");
                        LocalDateTime localDateTime = list031_1.get(i).getDateTime().toInstant()
                                .atZone(ZoneId.systemDefault())
                                .toLocalDateTime();
                        alarmLog.setCreateTime(localDateTime);

                        Map<String, String> map031 = new HashMap<>();
                        map031.put(dataPointId031_1, dataPointValue031_1);
                        map031.put(dataPointId031_2, dataPointValue031_2);
                        map031.put(dataPointId031_3, dataPointValue031_3);
                        alarmLog.setAlarmData(JSON.toJSONString(map031));

                        return alarmLog;
                    }
                }
            }
        }

        return alarmLog;
    }

    /**
     * 处理电流三相不平衡
     * @param deviceMetricsQuery
     * @param alarmConfiguration
     * @param alarmLogLast
     * @param upgrade
     * @return
     */
    private AlarmLog handleCurrent(DeviceMetricsQuery deviceMetricsQuery, AlarmConfiguration alarmConfiguration, AlarmLog alarmLogLast, Boolean upgrade){
        AlarmLog alarmLog = null;

        //获取第一个采集点的数据
        String dataPointId032_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
        deviceMetricsQuery.setMetric(dataPointId032_1);
        String index032 = getIndex(dataPointId032_1);
        String businessType = getBusinessType(dataPointId032_1);

        List<DeviceMetricData> list032_1 = devRpcClient.queryDeviceMetrics(index032, deviceMetricsQuery);
        //获取第二个采集点的数据
        String dataPointId032_2 = alarmConfiguration.getAlarmConfigurationDetailsList().get(1).getDataPointId();
        deviceMetricsQuery.setMetric(dataPointId032_2);
        List<DeviceMetricData> list032_2 = devRpcClient.queryDeviceMetrics(index032, deviceMetricsQuery);
        //获取第三个采集点的数据
        String dataPointId032_3 = alarmConfiguration.getAlarmConfigurationDetailsList().get(2).getDataPointId();
        deviceMetricsQuery.setMetric(dataPointId032_3);
        List<DeviceMetricData> list032_3 = devRpcClient.queryDeviceMetrics(index032, deviceMetricsQuery);

        String trend032 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getTrend();
        for (int i = 0; i < list032_1.size(); i++) {
            String dataPointValue032_1 = list032_1.get(i).getValue();
            String dataPointValue032_2 = list032_2.get(i).getValue();
            String dataPointValue032_3 = list032_3.get(i).getValue();
            Float I1 = Float.valueOf(dataPointValue032_1);
            Float I2 = Float.valueOf(dataPointValue032_2);
            Float I3 = Float.valueOf(dataPointValue032_3);
            Float average = (I1 + I2 + I3) / 3;
            Float i1 = Math.abs(I1 - average) / average;
            Float i2 = Math.abs(I2 - average) / average;
            Float i3 = Math.abs(I3 - average) / average;

            if (alarmConfiguration.getIsMultilevel()) {//如果是多级
                Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                if (compareValue(i1, trend032, threshold2) || compareValue(i2, trend032, threshold2) || compareValue(i3, trend032, threshold2)) {
                    if (null != upgrade && upgrade) {
                        handleUpgrade(alarmLogLast, alarmConfiguration, list032_1.get(i).getDateTime(), businessType);
                        break;
                    }

                    alarmLog = new AlarmLog();
                    alarmLog.setLevel("2");
                    LocalDateTime localDateTime = list032_1.get(i).getDateTime().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime();
                    alarmLog.setCreateTime(localDateTime);

                    Map<String, String> map032 = new HashMap<>();
                    map032.put(dataPointId032_1, dataPointValue032_1);
                    map032.put(dataPointId032_2, dataPointValue032_2);
                    map032.put(dataPointId032_3, dataPointValue032_3);
                    alarmLog.setAlarmData(JSON.toJSONString(map032));

                    return alarmLog;
                }


                if (null != upgrade && upgrade) {
                    continue;
                }
                Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                if (compareValue(i1, trend032, threshold) || compareValue(i2, trend032, threshold) || compareValue(i3, trend032, threshold)) {
                    alarmLog = new AlarmLog();
                    alarmLog.setLevel("1");
                    LocalDateTime localDateTime = list032_1.get(i).getDateTime().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime();
                    alarmLog.setCreateTime(localDateTime);

                    Map<String, String> map032 = new HashMap<>();
                    map032.put(dataPointId032_1, dataPointValue032_1);
                    map032.put(dataPointId032_2, dataPointValue032_2);
                    map032.put(dataPointId032_3, dataPointValue032_3);
                    alarmLog.setAlarmData(JSON.toJSONString(map032));

                    return alarmLog;
                }
            } else {//如果不是多级，则根据报警级别判断
                if (null != upgrade && upgrade) {
                    break;
                }

                if (alarmConfiguration.getLevel().equals("2")) {
                    Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                    if (compareValue(i1, trend032, threshold2) || compareValue(i2, trend032, threshold2) || compareValue(i3, trend032, threshold2)) {
                        alarmLog = new AlarmLog();
                        alarmLog.setLevel("2");
                        LocalDateTime localDateTime = list032_1.get(i).getDateTime().toInstant()
                                .atZone(ZoneId.systemDefault())
                                .toLocalDateTime();
                        alarmLog.setCreateTime(localDateTime);

                        Map<String, String> map032 = new HashMap<>();
                        map032.put(dataPointId032_1, dataPointValue032_1);
                        map032.put(dataPointId032_2, dataPointValue032_2);
                        map032.put(dataPointId032_3, dataPointValue032_3);
                        alarmLog.setAlarmData(JSON.toJSONString(map032));

                        return alarmLog;
                    }
                }

                if (alarmConfiguration.getLevel().equals("1")) {
                    Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                    if (compareValue(i1, trend032, threshold) || compareValue(i2, trend032, threshold) || compareValue(i3, trend032, threshold)) {
                        alarmLog = new AlarmLog();
                        alarmLog.setLevel("1");
                        LocalDateTime localDateTime = list032_1.get(i).getDateTime().toInstant()
                                .atZone(ZoneId.systemDefault())
                                .toLocalDateTime();
                        alarmLog.setCreateTime(localDateTime);

                        Map<String, String> map032 = new HashMap<>();
                        map032.put(dataPointId032_1, dataPointValue032_1);
                        map032.put(dataPointId032_2, dataPointValue032_2);
                        map032.put(dataPointId032_3, dataPointValue032_3);
                        alarmLog.setAlarmData(JSON.toJSONString(map032));

                        return alarmLog;
                    }
                }
            }
        }

        return alarmLog;
    }

    /**
     * 处理采集故障
     * @param deviceMetricsQuery
     * @param alarmConfiguration
     * @param alarmLogLast
     * @param upgrade
     * @return
     */
    private AlarmLog handleCollection(DeviceMetricsQuery deviceMetricsQuery, AlarmConfiguration alarmConfiguration, AlarmLog alarmLogLast, Boolean upgrade){
        AlarmLog alarmLog = null;

        //获取第一个采集点的数据
        String dataPointId041_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
        deviceMetricsQuery.setMetric(dataPointId041_1);
        String index041 = getIndex(dataPointId041_1);
        String businessType = getBusinessType(dataPointId041_1);

        List<DeviceMetricData> list041_1 = devRpcClient.queryDeviceMetrics(index041, deviceMetricsQuery);

        if (alarmConfiguration.getIsMultilevel()) {//如果是多级
            Long threshold2 = Long.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
            CollectFaultsModel collectFaultsModel2 = findLongDurationSegments(list041_1, threshold2, businessType);
            if (null != collectFaultsModel2) {
                if (null != upgrade && upgrade) {
                    log.info("报警升级:{}", JSON.toJSONString(alarmLogLast));
                    alarmLogLast.setLevel("2");
                    alarmLogService.updateById(alarmLogLast);

                    handleUpgrade(alarmLogLast, alarmConfiguration, collectFaultsModel2.getLastTime(), businessType);
                    return null;
                }

                alarmLog = new AlarmLog();
                alarmLog.setLevel("2");
                LocalDateTime localDateTime = collectFaultsModel2.getLastTime().toInstant()
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime();
                alarmLog.setCreateTime(localDateTime);

                Map<String, String> map041 = new HashMap<>();
                map041.put(dataPointId041_1, collectFaultsModel2.getValue());
                alarmLog.setAlarmData(JSON.toJSONString(map041));

                return alarmLog;
            }


            if (null != upgrade && upgrade) {
                return null;
            }
            Long threshold = Long.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
            CollectFaultsModel collectFaultsModel = findLongDurationSegments(list041_1, threshold, businessType);
            if (null != collectFaultsModel) {
                alarmLog = new AlarmLog();
                alarmLog.setLevel("1");
                LocalDateTime localDateTime = collectFaultsModel.getLastTime().toInstant()
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime();
                alarmLog.setCreateTime(localDateTime);

                Map<String, String> map041 = new HashMap<>();
                map041.put(dataPointId041_1, collectFaultsModel.getValue());
                alarmLog.setAlarmData(JSON.toJSONString(map041));

                return alarmLog;
            }
        } else {//如果不是多级，则根据报警级别判断
            if (null != upgrade && upgrade) {
                return null;
            }

            if (alarmConfiguration.getLevel().equals("2")) {
                Long threshold2 = Long.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                CollectFaultsModel collectFaultsModel2 = findLongDurationSegments(list041_1, threshold2, businessType);
                if (null != collectFaultsModel2) {
                    alarmLog = new AlarmLog();
                    alarmLog.setLevel("2");
                    LocalDateTime localDateTime = collectFaultsModel2.getLastTime().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime();
                    alarmLog.setCreateTime(localDateTime);

                    Map<String, String> map041 = new HashMap<>();
                    map041.put(dataPointId041_1, collectFaultsModel2.getValue());
                    alarmLog.setAlarmData(JSON.toJSONString(map041));

                    return alarmLog;
                }
            }
            if (alarmConfiguration.getLevel().equals("1")) {
                Long threshold = Long.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                CollectFaultsModel collectFaultsModel = findLongDurationSegments(list041_1, threshold, businessType);
                if (null != collectFaultsModel) {
                    alarmLog = new AlarmLog();
                    alarmLog.setLevel("1");
                    LocalDateTime localDateTime = collectFaultsModel.getLastTime().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime();
                    alarmLog.setCreateTime(localDateTime);

                    Map<String, String> map041 = new HashMap<>();
                    map041.put(dataPointId041_1, collectFaultsModel.getValue());
                    alarmLog.setAlarmData(JSON.toJSONString(map041));

                    return alarmLog;
                }
            }
        }

        return alarmLog;
    }

    /**
     * 获取ES索引
     * @param dataPointId
     * @return
     */
    private String getIndex(String dataPointId){
        String index = "";
        if (dataPointId.startsWith("P-E")) {
            index = "device_metrics";
        } else if(dataPointId.startsWith("P-M-4-Temp")){
            index = "es-mixer_metric";
        }else {
            index = "device_metrics_electricity";
        }
        return index;
    }

    /**
     * 获取业务类型（rtmc/rtem）
     * @param dataPointId
     * @return
     */
    private String getBusinessType(String dataPointId){
        String result = "rtem";
        if (dataPointId.startsWith("P-E")) {
            result = "rtmc";
        }
        return result;
    }


    /**
     * 创建报警记录
     * @param alarmLog
     */
    private void createAlarm(AlarmLog alarmLog) {
        alarmLogService.save(alarmLog);
        log.info("生成报警:{}", JSON.toJSONString(alarmLog));

        AlarmLogDetails alarmLogDetails = new AlarmLogDetails();
        alarmLogDetails.setAlarmLogId(alarmLog.getAlarmLogId());
        alarmLogDetails.setOperate(String.valueOf(AlarmOperateType.CREATE.getCode()));
        alarmLogDetails.setDescription(String.valueOf(AlarmOperateType.CREATE.getDescription()));
        log.info("添加报警产生记录:{}", JSON.toJSONString(alarmLogDetails));
        alarmLogDetailsService.addDetails(alarmLogDetails);
    }

    /**
     * 处理报警升级
     * @return
     */
    private void handleUpgrade(AlarmLog alarmLogLast, AlarmConfiguration alarmConfiguration,
                               Date date, String businessType){
        log.info("报警升级:{}", JSON.toJSONString(alarmLogLast));
        alarmLogLast.setLevel("2");
        LocalDateTime localDateTime = date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        alarmLogLast.setCreateTime(localDateTime);
        alarmLogService.updateById(alarmLogLast);

        List<String> roleList = new ArrayList<>();
        roleList.add(businessType + "sho");
        roleList.add(businessType + "hpt");
        alarmLogDetailsService.sendEmail(alarmLogLast, businessType, roleList, false, alarmConfiguration.getName(),
                AlarmMailTemplateEnum.UPGRADE_LEVEL.getTemplate(), null);
        log.info("报警升级,报警信息更新完成:{}", JSON.toJSONString(alarmLogLast));
    }

    /**
     * 处理报警触发
     * @return
     */
    private AlarmLog handleTrigger(Boolean convergence, TreeMap<Date,String> convergenceMap, String alarmLevel, Date date, String alarmData){
        if(null != convergence && convergence){
            if(!convergenceMap.containsKey(date)){//这里一定要判断containsKey，否则一般报警的数据会覆盖严重报警数据
                convergenceMap.put(date, alarmLevel + "_" + alarmData);
            }
            return null;
        }else {
            AlarmLog alarmLog = new AlarmLog();
            alarmLog.setLevel(alarmLevel);
            LocalDateTime localDateTime = date.toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
            alarmLog.setCreateTime(localDateTime);
            alarmLog.setAlarmData(alarmData);

            return alarmLog;
        }
    }

    /**
     * 获取m分钟前的时间
     * @param inputDate
     * @param m
     * @return
     */
    public static Date getTimeMinutesAgo(Date inputDate, Integer m) {
        long thirtyMinutesInMillis = m * 60 * 1000L;
        return new Date(inputDate.getTime() - thirtyMinutesInMillis);
    }

    /**
     * 查找deviceMetricDataList中数据保持不变的时长 大于 minute，的信息
     * @param deviceMetricDataList
     * @param minute
     * @return
     */
    public CollectFaultsModel findLongDurationSegments(List<DeviceMetricData> deviceMetricDataList, Long minute, String businessType) {

        CollectFaultsModel collectFaultsModel = null;
        if (deviceMetricDataList == null || deviceMetricDataList.size() <= 1) {
            return collectFaultsModel;
        }

        Date segmentStart = deviceMetricDataList.get(0).getDateTime();
        String currentValue = deviceMetricDataList.get(0).getValue();
        Date lastTime = deviceMetricDataList.get(0).getDateTime();

//        log.info("原始，currentValue：" + currentValue);
//        log.info("原始，lastTime：" + lastTime);

        long duration;
        for (int i = 0; i < deviceMetricDataList.size(); i++) {
            DeviceMetricData current = deviceMetricDataList.get(i);
            if (!current.getValue().equals(currentValue)) {
                duration = lastTime.getTime() - segmentStart.getTime();
                if (duration >= TimeUnit.MINUTES.toMillis(minute)) {
                    log.info("触发，segmentStart：{}", segmentStart);
                    log.info("触发，lastTime：{}", lastTime);
                    log.info("触发，currentValue：{}", currentValue);

                    if("rtmc".equals(businessType) && !checkInProd(segmentStart, lastTime)){//如果这段时间中，存在未生产状态，不产生报警
                        log.info("检测到这段时间中({}-{})，存在未生产状态，不产生报警",segmentStart,lastTime);
                        continue;
                    }

                    collectFaultsModel = new CollectFaultsModel();
                    collectFaultsModel.setLastTime(lastTime);
                    collectFaultsModel.setValue(currentValue);
                    return collectFaultsModel;
                }
                segmentStart = current.getDateTime();
                currentValue = current.getValue();

//                log.info("检测到更长时段，currentValue：" + currentValue);
//                log.info("检测到更长时段，lastTime：" + lastTime);
            }
            lastTime = current.getDateTime();
        }

        // 检查最后一段
        long lastDuration = lastTime.getTime() - segmentStart.getTime();
        if (lastDuration >= TimeUnit.MINUTES.toMillis(minute)) {
            log.info("最后一段-触发，segmentStart：{}", segmentStart);
            log.info("最后一段-触发，lastTime：{}", lastTime);
            log.info("最后一段-触发-触发，currentValue：{}", currentValue);

            if(!checkInProd(segmentStart, lastTime)){//如果这段时间中，存在未生产状态，不产生报警
                log.info("检测到这段时间中({}-{})，存在未生产状态，不产生报警",segmentStart,lastTime);
                return null;
            }

            collectFaultsModel = new CollectFaultsModel();
            collectFaultsModel.setLastTime(lastTime);
            collectFaultsModel.setValue(currentValue);
            return collectFaultsModel;

        }

        return collectFaultsModel;
    }

    /**
     * 检查一段时间内的生产状态
     * @param startTime
     * @param endTime
     * @return
     */
    public Boolean checkInProd(Date startTime, Date endTime){
        Boolean result = true;

        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        deviceMetricsQuery.setSortAscending(true);
//        deviceMetricsQuery.setPageSize(1000000);
        deviceMetricsQuery.setPageSize(10000);
        deviceMetricsQuery.setProductNo("EXT3LINEINPROD");

//        deviceMetricsQuery.setStartTime(startTime);
//        deviceMetricsQuery.setEndTime(endTime);

        deviceMetricsQuery.setStartTimestamp(startTime.toInstant().toEpochMilli());
        deviceMetricsQuery.setEndTimestamp(endTime.toInstant().toEpochMilli());

        log.info("startTime_toEpochMilli:{}", startTime.toInstant().toEpochMilli());
        log.info("startTime_getTime:{}", startTime.getTime());
        log.info("endTime_toEpochMilli:{}", endTime.toInstant().toEpochMilli());
        log.info("endTime_getTime:{}", endTime.getTime());

        log.info("查询生产状态，发送数据:{}", JSON.toJSONString(deviceMetricsQuery));
        List<DeviceMetricData> deviceMetricDataList = devRpcClient.queryDeviceMetrics("ext3_line_in_prod", deviceMetricsQuery);

        if(null == deviceMetricDataList || deviceMetricDataList.isEmpty()){
            log.info("未获取到生产状态，不产生报警");
            return false;
        }

        StringBuilder deviceMetricDataStr = new StringBuilder("|");
        for(DeviceMetricData data : deviceMetricDataList){
            deviceMetricDataStr.append(data.getDateTime()).append("_").append(data.getLineInProd()).append("|");
        }
        log.info("查到生产状态:{}", deviceMetricDataStr);

        for(DeviceMetricData data : deviceMetricDataList){
            if(null == data.getLineInProd() || 0==data.getLineInProd()){
                log.info("当前为非生产状态，不产生报警:{}", JSON.toJSONString(data));
                return false;
            }
        }

        return result;
    }

    /**
     * 根据不同的trend，灵活比较 f1和f2
     * @param f1
     * @param trend
     * @param f2
     * @return
     */
    public static Boolean compareValue(Float f1, String trend, Float f2) {
        Boolean compareResult = false;
        switch (trend) {
            case ">":
                compareResult = f1 > f2;
                break;
            case ">=":
                compareResult = f1 >= f2;
                break;
            case "=":
                compareResult = f1.equals(f2);
                break;
            case "<":
                compareResult = f1 < f2;
                break;
            case "<=":
                compareResult = f1 <= f2;
                break;
        }

        return compareResult;
    }


    /**
     * 获取满足时间窗口条件的最后一个元素
     *
     * @param dataMap  按时间排序的数据映射
     * @param duration 时间窗口长度(分钟)
     * @param count    元素数量阈值
     * @return 满足条件的最后一个元素，若无则返回null
     */
    public static Map.Entry<Date, String> getLastOverflowElement(NavigableMap<Date, String> dataMap, Integer duration, Integer count) {
        for (Date currentKey : dataMap.keySet()) {
            // 计算duration分钟前的时间点
            Date oneMinuteBefore = new Date(currentKey.getTime() - duration*60*1000);

            // 获取duration分钟前到当前元素的子映射
            NavigableMap<Date, String> subMap = dataMap.subMap(
                    oneMinuteBefore, false,    // 不包含当前元素
                    currentKey, true          // 包含当前元素
            );


            if (subMap.size() > count) {
                log.info("满足条件:");

                log.info("dataMap:{}", dataMap);
                log.info("dataMap_start:{}", dataMap.firstEntry());
                log.info("dataMap_end:{}", dataMap.lastEntry());
                log.info("subMap:{}", subMap);
                log.info("subMap_start:{}", subMap.firstEntry());
                log.info("subMap_end:{}", subMap.lastEntry());

                Set<Map.Entry<Date, String>> set = subMap.entrySet();
                String level = "1";
                for(Map.Entry<Date, String> map : set){
                    log.info("{}:{}", map.getKey(), map.getValue());
                    if("2".equals(map.getValue().split("_")[0])){
                        level = "2";
                        break;
                    }
                }
                log.info("level:{}", level);
                Map.Entry<Date, String> lastEntry = subMap.lastEntry();
                Date key = lastEntry.getKey();
                subMap.put(key, level + "_" + lastEntry.getValue().split("_")[1]);

                log.info("返回元素:{}", subMap.lastEntry());
                return subMap.lastEntry();
            }
        }
        return null;
    }


    /**
     * 使用二分查找找到最接近的时间匹配
     */
    private static DeviceMetricData findClosestMatch(DeviceMetricData target,
                                                     List<DeviceMetricData> sortedList) {
        int left = 0;
        int right = sortedList.size() - 1;
        DeviceMetricData closest = null;
        long minTimeDifference = Long.MAX_VALUE;

        // 二分查找最接近的时间
        while (left <= right) {
            int mid = left + (right - left) / 2;
            DeviceMetricData midData = sortedList.get(mid);

            long timeDiff = Math.abs(midData.getDateTime().getTime() - target.getDateTime().getTime());

            // 更新最接近的元素
            if (timeDiff < minTimeDifference) {
                minTimeDifference = timeDiff;
                closest = midData;
            }

            // 比较时间并调整搜索范围
            if (midData.getDateTime().before(target.getDateTime())) {
                left = mid + 1;
            } else if (midData.getDateTime().after(target.getDateTime())) {
                right = mid - 1;
            } else {
                // 找到完全匹配的时间
                return midData;
            }
        }

        // 检查相邻元素是否有更接近的匹配
        if (closest != null) {
            int closestIndex = sortedList.indexOf(closest);

            // 检查前一个元素
            if (closestIndex > 0) {
                DeviceMetricData prevData = sortedList.get(closestIndex - 1);
                long prevDiff = Math.abs(prevData.getDateTime().getTime() - target.getDateTime().getTime());
                if (prevDiff < minTimeDifference) {
                    closest = prevData;
                    minTimeDifference = prevDiff;
                }
            }

            // 检查后一个元素
            if (closestIndex < sortedList.size() - 1) {
                DeviceMetricData nextData = sortedList.get(closestIndex + 1);
                long nextDiff = Math.abs(nextData.getDateTime().getTime() - target.getDateTime().getTime());
                if (nextDiff < minTimeDifference) {
                    closest = nextData;
                }
            }
        }

        //如果最接近的元素时间差大于5秒，则返回null
        if (closest != null && minTimeDifference > TimeUnit.SECONDS.toMillis(5)) {
            return null;
        }

        return closest;
    }

    public static void main(String[] args) {
        // 测试用例
        NavigableMap<Date, String> testMap = new TreeMap<>();
        Date baseTime = new Date();

        // 填充测试数据(间隔5秒)
        for (int i = 0; i < 20; i++) {
//            testMap.put(new Date(baseTime.getTime() + i * 5000), i>3?"1_Value-" + i:"2_Value-" + i);
            testMap.put(new Date(baseTime.getTime() + i * 5000),  "1_Value-" + i);
        }
        Map.Entry<Date, String> result = getLastOverflowElement(testMap, 1, 10);
        System.out.println("检测结果: " + result);
    }
}