package com.goodyear.xiot.alarm.srv.job;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.constant.AlarmConfigurationType;
import com.goodyear.xiot.alarm.api.model.constant.AlarmOperateType;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.models.CollectFaultsModel;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricsQuery;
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
@Configuration
@EnableScheduling
public class AlarmRecoverJob {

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

    @Scheduled(fixedRate = 60000)
    private void alarmRecover() {
        log.info("AlarmRecoverJob-开始");
        long startTimeLong = System.nanoTime();

        List<String> statusList = new ArrayList<>();
        statusList.add(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);
        statusList.add(AlarmBizConstant.ALARM_CONFIRMED_GTY_YES);

        List<AlarmLog> alarmLogList = alarmLogService.list(new LambdaQueryWrapper<AlarmLog>()
                .in(AlarmLog::getStatus, statusList));


        log.info("搜到条数：{}", alarmLogList.size());
        log.info("搜到数据：{}", JSON.toJSONString(alarmLogList));

        for (AlarmLog alarmLog : alarmLogList) {

            try {
                log.info("alarmLog：{}", JSON.toJSONString(alarmLog));

                //获取报警配置
                AlarmConfiguration alarmConfiguration = alarmConfigurationService.getById(alarmLog.getAlarmConId());
                log.info("alarmConfiguration：{}", JSON.toJSONString(alarmConfiguration));

                if(!alarmConfiguration.getType().equals(AlarmConfigurationType.single.getCode())
                        && !alarmConfiguration.getType().equals(AlarmConfigurationType.difference.getCode())
                        && !alarmConfiguration.getType().equals(AlarmConfigurationType.voltage.getCode())
                        && !alarmConfiguration.getType().equals(AlarmConfigurationType.current.getCode())){
                    //todo 报警记录冗余存储报警类型后，修改该逻辑，在上面查询报警记录时加查询条件即可
                    continue;//这里只处理 单值、差值、电压三相不平衡、电流三相不平衡 的报警恢复
                }

                //获取报警配置详情
                List<AlarmConfigurationDetails> alarmConfigurationDetailsList = alarmConfigurationDetailsService.list(
                        new LambdaQueryWrapper<AlarmConfigurationDetails>()
                                .eq(AlarmConfigurationDetails::getAlarmConId, alarmConfiguration.getAlarmConId()));

                Date endTime = new Date();
                if (!alarmConfigurationDetailsList.isEmpty()) {
                    //获取第一个采集点
                    String dataPointId = alarmConfigurationDetailsList.get(0).getDataPointId();

                    if (null == dataPointId) {
                        log.info("dataPointId为空，跳过本次循环");
                        continue;
                    }

                    //获取最新一条数据的时间,作为endTime
                    endTime = getTimeOfLastOneData(dataPointId);
                    if (null == endTime) {
                        log.info("查询范围内未获取到最新一条数据的时间（请检查数据延迟是否过大），跳过本次循环");
                        continue;
                    }
                }

                //用endTime和报警配置中的“报警恢复时间”，计算startTime
//                //这里在 AlarmRecoveryTime的基础上再加一分钟，考虑到“041-采集故障”类型的报警，检测范围必须大于“报警恢复时长”
//                Date startTime = getTimeMinutesAgo(endTime, Integer.parseInt(alarmConfiguration.getAlarmRecoveryTime())+1);

                //这里在 AlarmRecoveryTime的基础上再加5秒钟，考虑到“041-采集故障”类型的报警，检测范围必须大于“报警恢复时长”
                Date startTime = getTimeSecondsAgo(endTime, Integer.parseInt(alarmConfiguration.getAlarmRecoveryTime())*60 + 1);
                Date createTime = Date.from(alarmLog.getCreateTime().atZone(ZoneId.systemDefault()).toInstant());
                log.info("startTime:{}", startTime);
                log.info("createTime:{}", createTime);
                if (startTime.before(createTime)) {//如果startTime 在 “报警产生时间（原始数据）”之前，则跳过本次循环
                    log.info("未达到报警产生时间间隔，跳过本次循环");
                    continue;
                } else {//如果startTime 不在 “报警产生时间（原始数据）”之前，则检测报警是否恢复
                    Boolean result = check(alarmConfiguration, startTime, endTime);
                    log.info("result：{}", result);

                    if (!result) {
                        //设置报警恢复时间
                        LocalDateTime recoveryTime = endTime.toInstant()
                                .atZone(ZoneId.systemDefault())
                                .toLocalDateTime();
                        alarmLog.setRecoveryTime(recoveryTime);
                        alarmLogService.updateById(alarmLog);

                        //添加报警恢复记录
                        AlarmLogDetails newAlarmLogDetails = new AlarmLogDetails();
                        newAlarmLogDetails.setAlarmLogId(alarmLog.getAlarmLogId());
                        newAlarmLogDetails.setOperate(String.valueOf(AlarmOperateType.RECOVER.getCode()));
                        newAlarmLogDetails.setDescription(String.valueOf(AlarmOperateType.RECOVER.getDescription()));
                        log.info("添加报警恢复记录:{}", JSON.toJSONString(newAlarmLogDetails));
                        alarmLogDetailsService.addDetails(newAlarmLogDetails);
                    }
                }

            }catch (Exception e){
                log.error(e.toString());
            }
        }

        long endTimeLong = System.nanoTime();
        long durationLong = endTimeLong - startTimeLong;
        log.info("AlarmRecoverJob-结束,执行时间: ({} ms)", String.format("%.3f", durationLong / 1_000_000.0));
    }


    private Boolean check(AlarmConfiguration alarmConfiguration, Date startTime, Date endTime) {

        Boolean result = false;

        //获取报警配置详情
        List<AlarmConfigurationDetails> alarmConfigurationDetailsList = alarmConfigurationDetailsService.list(
                new LambdaQueryWrapper<AlarmConfigurationDetails>()
                        .eq(AlarmConfigurationDetails::getAlarmConId, alarmConfiguration.getAlarmConId()));
        alarmConfiguration.setAlarmConfigurationDetailsList(alarmConfigurationDetailsList);

        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        deviceMetricsQuery.setSortAscending(true);
        deviceMetricsQuery.setPageSize(1000);
        deviceMetricsQuery.setStartTime(startTime);
        deviceMetricsQuery.setEndTime(endTime);

        //告警记录
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmConId(alarmConfiguration.getAlarmConId());
        alarmLog.setStatus(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);

        //根据类型做不同处理，判断是否触发报警
        switch (AlarmConfigurationType.fromCode(alarmConfiguration.getType())) {//类型 011：单值，021：差值，031：电压三项不平衡，032：电流三项不平衡，041：采集故障 051：多级
            case single://单值
                //获取第一个采集点的数据
                String dataPointId011_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
                deviceMetricsQuery.setMetric(dataPointId011_1);
                String index011 = getIndex(dataPointId011_1);

                List<DeviceMetricData> list011_1 = devRpcClient.queryDeviceMetrics(index011, deviceMetricsQuery);
                AlarmConfigurationDetails details011_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0);

                String trend011 = details011_1.getTrend();
                if ("out".equals(trend011)) {

                    for (int i = 0; i < list011_1.size(); i++) {
                        String dataPointValue011_1 = list011_1.get(i).getValue();
                        Float value011 = Float.valueOf(dataPointValue011_1);

                        if (alarmConfiguration.getIsMultilevel()) {//如果是多级

                            String[] ss2 = details011_1.getThreshold2().split("-");
                            Float threshold2_1 = Float.valueOf(ss2[0]);
                            Float threshold2_2 = Float.valueOf(ss2[1]);
                            if (compareValue(value011, "<", threshold2_1) || compareValue(value011, ">", threshold2_2)) {
                                alarmLog.setLevel("2");
                                LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                alarmLog.setCreateTime(localDateTime);

                                Map<String, String> map051 = new HashMap<>();
                                map051.put(dataPointId011_1, dataPointValue011_1);
                                alarmLog.setAlarmData(JSON.toJSONString(map051));

                                return true;
                            }

                            String[] ss = details011_1.getThreshold().split("-");
                            Float threshold1_1 = Float.valueOf(ss[0]);
                            Float threshold1_2 = Float.valueOf(ss[1]);
                            if (compareValue(value011, "<", threshold1_1) || compareValue(value011, ">", threshold1_2)) {
                                alarmLog.setLevel("1");
                                LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                alarmLog.setCreateTime(localDateTime);

                                Map<String, String> map051 = new HashMap<>();
                                map051.put(dataPointId011_1, dataPointValue011_1);
                                alarmLog.setAlarmData(JSON.toJSONString(map051));

                                return true;
                            }

                        } else {//如果不是多级，则根据报警级别判断
                            if (alarmConfiguration.getLevel().equals("2")) {
                                String[] ss2 = details011_1.getThreshold2().split("-");
                                Float threshold2_1 = Float.valueOf(ss2[0]);
                                Float threshold2_2 = Float.valueOf(ss2[1]);
                                if (compareValue(value011, "<", threshold2_1) || compareValue(value011, ">", threshold2_2)) {
                                    alarmLog.setLevel("2");
                                    LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDateTime();
                                    alarmLog.setCreateTime(localDateTime);

                                    Map<String, String> map051 = new HashMap<>();
                                    map051.put(dataPointId011_1, dataPointValue011_1);
                                    alarmLog.setAlarmData(JSON.toJSONString(map051));

                                    return true;
                                }
                            }

                            if (alarmConfiguration.getLevel().equals("1")) {
                                String[] ss = details011_1.getThreshold().split("-");
                                Float threshold1_1 = Float.valueOf(ss[0]);
                                Float threshold1_2 = Float.valueOf(ss[1]);
                                if (compareValue(value011, "<", threshold1_1) || compareValue(value011, ">", threshold1_2)) {
                                    alarmLog.setLevel("1");
                                    LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDateTime();
                                    alarmLog.setCreateTime(localDateTime);

                                    Map<String, String> map051 = new HashMap<>();
                                    map051.put(dataPointId011_1, dataPointValue011_1);
                                    alarmLog.setAlarmData(JSON.toJSONString(map051));

                                    return true;
                                }
                            }
                        }
                    }

                } else if ("in".equals(trend011)) {

                    for (int i = 0; i < list011_1.size(); i++) {
                        String dataPointValue011_1 = list011_1.get(i).getValue();
                        Float value011 = Float.valueOf(dataPointValue011_1);

                        if (alarmConfiguration.getIsMultilevel()) {//如果是多级

                            String[] ss2 = details011_1.getThreshold2().split("-");
                            Float threshold2_1 = Float.valueOf(ss2[0]);
                            Float threshold2_2 = Float.valueOf(ss2[1]);
                            if (compareValue(value011, ">", threshold2_1) || compareValue(value011, "<", threshold2_2)) {
                                alarmLog.setLevel("2");
                                LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                alarmLog.setCreateTime(localDateTime);

                                Map<String, String> map051 = new HashMap<>();
                                map051.put(dataPointId011_1, dataPointValue011_1);
                                alarmLog.setAlarmData(JSON.toJSONString(map051));

                                return true;
                            }

                            String[] ss = details011_1.getThreshold().split("-");
                            Float threshold1_1 = Float.valueOf(ss[0]);
                            Float threshold1_2 = Float.valueOf(ss[1]);
                            if (compareValue(value011, ">", threshold1_1) || compareValue(value011, "<", threshold1_2)) {
                                alarmLog.setLevel("1");
                                LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                alarmLog.setCreateTime(localDateTime);

                                Map<String, String> map051 = new HashMap<>();
                                map051.put(dataPointId011_1, dataPointValue011_1);
                                alarmLog.setAlarmData(JSON.toJSONString(map051));

                                return true;
                            }

                        } else {//如果不是多级，则根据报警级别判断
                            if (alarmConfiguration.getLevel().equals("2")) {
                                String[] ss2 = details011_1.getThreshold2().split("-");
                                Float threshold2_1 = Float.valueOf(ss2[0]);
                                Float threshold2_2 = Float.valueOf(ss2[1]);
                                if (compareValue(value011, ">", threshold2_1) || compareValue(value011, "<", threshold2_2)) {
                                    alarmLog.setLevel("2");
                                    LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDateTime();
                                    alarmLog.setCreateTime(localDateTime);

                                    Map<String, String> map051 = new HashMap<>();
                                    map051.put(dataPointId011_1, dataPointValue011_1);
                                    alarmLog.setAlarmData(JSON.toJSONString(map051));

                                    return true;
                                }
                            }

                            if (alarmConfiguration.getLevel().equals("1")) {
                                String[] ss = details011_1.getThreshold().split("-");
                                Float threshold1_1 = Float.valueOf(ss[0]);
                                Float threshold1_2 = Float.valueOf(ss[1]);
                                if (compareValue(value011, ">", threshold1_1) || compareValue(value011, "<", threshold1_2)) {
                                    alarmLog.setLevel("1");
                                    LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDateTime();
                                    alarmLog.setCreateTime(localDateTime);

                                    Map<String, String> map051 = new HashMap<>();
                                    map051.put(dataPointId011_1, dataPointValue011_1);
                                    alarmLog.setAlarmData(JSON.toJSONString(map051));

                                    return true;
                                }
                            }
                        }
                    }
                } else {

                    for (int i = 0; i < list011_1.size(); i++) {

                        String dataPointValue011_1 = list011_1.get(i).getValue();
                        Float value011 = Float.valueOf(dataPointValue011_1);


                        if (alarmConfiguration.getIsMultilevel()) {//如果是多级
                            Float threshold2 = Float.valueOf(details011_1.getThreshold2());
                            if (compareValue(value011, trend011, threshold2)) {
                                alarmLog.setLevel("2");
                                LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                alarmLog.setCreateTime(localDateTime);

                                Map<String, String> map051 = new HashMap<>();
                                map051.put(dataPointId011_1, dataPointValue011_1);
                                alarmLog.setAlarmData(JSON.toJSONString(map051));

                                return true;
                            }

                            Float threshold = Float.valueOf(details011_1.getThreshold());
                            if (compareValue(value011, trend011, threshold)) {
                                alarmLog.setLevel("1");
                                LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                alarmLog.setCreateTime(localDateTime);

                                Map<String, String> map051 = new HashMap<>();
                                map051.put(dataPointId011_1, dataPointValue011_1);
                                alarmLog.setAlarmData(JSON.toJSONString(map051));

                                return true;
                            }

                        } else {//如果不是多级，则根据报警级别判断
                            if (alarmConfiguration.getLevel().equals("2")) {
                                Float threshold2 = Float.valueOf(details011_1.getThreshold2());
                                if (compareValue(value011, trend011, threshold2)) {
                                    alarmLog.setLevel("2");
                                    LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDateTime();
                                    alarmLog.setCreateTime(localDateTime);

                                    Map<String, String> map051 = new HashMap<>();
                                    map051.put(dataPointId011_1, dataPointValue011_1);
                                    alarmLog.setAlarmData(JSON.toJSONString(map051));

                                    return true;
                                }
                            }

                            if (alarmConfiguration.getLevel().equals("1")) {
                                Float threshold = Float.valueOf(details011_1.getThreshold());
                                if (compareValue(value011, trend011, threshold)) {
                                    alarmLog.setLevel("1");
                                    LocalDateTime localDateTime = list011_1.get(i).getDateTime().toInstant()
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDateTime();
                                    alarmLog.setCreateTime(localDateTime);

                                    Map<String, String> map051 = new HashMap<>();
                                    map051.put(dataPointId011_1, dataPointValue011_1);
                                    alarmLog.setAlarmData(JSON.toJSONString(map051));

                                    return true;
                                }
                            }
                        }
                    }
                }
                break;

            case difference://差值
                //获取第一个采集点的数据
                String dataPointId021_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
                deviceMetricsQuery.setMetric(dataPointId021_1);
                String index021 = getIndex(dataPointId021_1);

                List<DeviceMetricData> deviceMetricDataList1 = devRpcClient.queryDeviceMetrics(index021, deviceMetricsQuery);
                //获取第二个采集点的数据
                String dataPointId021_2 = alarmConfiguration.getAlarmConfigurationDetailsList().get(1).getDataPointId();
                deviceMetricsQuery.setMetric(dataPointId021_2);
                List<DeviceMetricData> deviceMetricDataList2 = devRpcClient.queryDeviceMetrics(index021, deviceMetricsQuery);

                int size = Math.min(deviceMetricDataList1.size(), deviceMetricDataList2.size());
                String trend021 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getTrend();
                for (int i = 0; i < size; i++) {

//                    String dataPointValue021_1 = deviceMetricDataList1.get(i).getValue();
//                    String dataPointValue021_2 = deviceMetricDataList2.get(i).getValue();


                    DeviceMetricData data1 = deviceMetricDataList1.get(i);
                    String dataPointValue021_1 = deviceMetricDataList1.get(i).getValue();

                    DeviceMetricData data2 = findClosestMatch(data1, deviceMetricDataList2);
                    if(null == data2){
                        log.info("未匹配到data2，data1:{}", JSON.toJSONString(data1));
                        continue;//没找到匹配的data2，跳过本次循环
                    }
                    String dataPointValue021_2 = data2.getValue();

                    Float abs = Math.abs(Float.valueOf(dataPointValue021_1) - Float.valueOf(dataPointValue021_2));

                    if (alarmConfiguration.getIsMultilevel()) {//如果是多级
                        Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                        if (compareValue(abs, trend021, threshold2)) {//严重报警阈值
                            alarmLog.setLevel("2");
                            LocalDateTime localDateTime = deviceMetricDataList1.get(i).getDateTime().toInstant()
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDateTime();
                            alarmLog.setCreateTime(localDateTime);

                            Map<String, String> map021 = new HashMap<>();
                            map021.put(dataPointId021_1, dataPointValue021_1);
                            map021.put(dataPointId021_2, dataPointValue021_2);
                            alarmLog.setAlarmData(JSON.toJSONString(map021));

                            return true;
                        }

                        Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                        if (compareValue(abs, trend021, threshold)) {//一般报警阈值
                            alarmLog.setLevel("1");
                            LocalDateTime localDateTime = deviceMetricDataList1.get(i).getDateTime().toInstant()
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDateTime();
                            alarmLog.setCreateTime(localDateTime);

                            Map<String, String> map021 = new HashMap<>();
                            map021.put(dataPointId021_1, dataPointValue021_1);
                            map021.put(dataPointId021_2, dataPointValue021_2);
                            alarmLog.setAlarmData(JSON.toJSONString(map021));

                            return true;
                        }
                    } else {//如果不是多级，则根据报警级别判断
                        if (alarmConfiguration.getLevel().equals("2")) {
                            Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                            if (compareValue(abs, trend021, threshold2)) {//严重报警阈值
                                alarmLog.setLevel("2");
                                LocalDateTime localDateTime = deviceMetricDataList1.get(i).getDateTime().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                alarmLog.setCreateTime(localDateTime);

                                Map<String, String> map021 = new HashMap<>();
                                map021.put(dataPointId021_1, dataPointValue021_1);
                                map021.put(dataPointId021_2, dataPointValue021_2);
                                alarmLog.setAlarmData(JSON.toJSONString(map021));

                                return true;
                            }
                        }

                        if (alarmConfiguration.getLevel().equals("1")) {
                            Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                            if (compareValue(abs, trend021, threshold)) {//一般报警阈值
                                alarmLog.setLevel("1");
                                LocalDateTime localDateTime = deviceMetricDataList1.get(i).getDateTime().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                alarmLog.setCreateTime(localDateTime);

                                Map<String, String> map021 = new HashMap<>();
                                map021.put(dataPointId021_1, dataPointValue021_1);
                                map021.put(dataPointId021_2, dataPointValue021_2);
                                alarmLog.setAlarmData(JSON.toJSONString(map021));

                                return true;
                            }
                        }
                    }
                }
                break;

            case voltage://电压三项不平衡
                //获取第一个采集点的数据
                String dataPointId031_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
                Float baseLine = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getBaseLine());
                deviceMetricsQuery.setMetric(dataPointId031_1);

                String index031 = getIndex(dataPointId031_1);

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

                            return true;
                        }

                        Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                        if (compareValue(f1, trend031, threshold) || compareValue(f2, trend031, threshold) || compareValue(f3, trend031, threshold)) {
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

                            return true;
                        }
                    } else {//如果不是多级，则根据报警级别判断
                        if (alarmConfiguration.getLevel().equals("2")) {
                            Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                            if (compareValue(f1, trend031, threshold2) || compareValue(f2, trend031, threshold2) || compareValue(f3, trend031, threshold2)) {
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

                                return true;
                            }
                        }
                        if (alarmConfiguration.getLevel().equals("1")) {
                            Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                            if (compareValue(f1, trend031, threshold) || compareValue(f2, trend031, threshold) || compareValue(f3, trend031, threshold)) {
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

                                return true;
                            }
                        }
                    }
                }
                break;

            case current://电流三项不平衡
                //获取第一个采集点的数据
                String dataPointId032_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
                deviceMetricsQuery.setMetric(dataPointId032_1);
                String index032 = getIndex(dataPointId032_1);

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

                            return true;
                        }

                        Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                        if (compareValue(i1, trend032, threshold) || compareValue(i2, trend032, threshold) || compareValue(i3, trend032, threshold)) {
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

                            return true;
                        }
                    } else {//如果不是多级，则根据报警级别判断
                        if (alarmConfiguration.getLevel().equals("2")) {
                            Float threshold2 = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold2());
                            if (compareValue(i1, trend032, threshold2) || compareValue(i2, trend032, threshold2) || compareValue(i3, trend032, threshold2)) {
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

                                return true;
                            }
                        }

                        if (alarmConfiguration.getLevel().equals("1")) {
                            Float threshold = Float.valueOf(alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getThreshold());
                            if (compareValue(i1, trend032, threshold) || compareValue(i2, trend032, threshold) || compareValue(i3, trend032, threshold)) {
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

                                return true;
                            }
                        }
                    }
                }
                break;

            case collection://采集故障  todo 注意这里的逻辑跟报警检测有很大区别，1.时长取“报警恢复时长”而非阈值，2.这里对startTime做特殊判断
                //获取第一个采集点的数据
                String dataPointId041_1 = alarmConfiguration.getAlarmConfigurationDetailsList().get(0).getDataPointId();
                deviceMetricsQuery.setMetric(dataPointId041_1);
                String index = getIndex(dataPointId041_1);

                List<DeviceMetricData> list041_1 = devRpcClient.queryDeviceMetrics(index, deviceMetricsQuery);

                if (alarmConfiguration.getIsMultilevel()) {//如果是多级
                    Long threshold2 = Long.valueOf(alarmConfiguration.getAlarmRecoveryTime());
                    CollectFaultsModel collectFaultsModel2 = findLongDurationSegments(list041_1, threshold2);
                    if (null != collectFaultsModel2) {
                        alarmLog.setLevel("2");
                        LocalDateTime localDateTime = collectFaultsModel2.getLastTime().toInstant()
                                .atZone(ZoneId.systemDefault())
                                .toLocalDateTime();
                        alarmLog.setCreateTime(localDateTime);

                        Map<String, String> map041 = new HashMap<>();
                        map041.put(dataPointId041_1, collectFaultsModel2.getValue());
                        alarmLog.setAlarmData(JSON.toJSONString(map041));

                        return true;
                    }

                    Long threshold = Long.valueOf(alarmConfiguration.getAlarmRecoveryTime());
                    CollectFaultsModel collectFaultsModel = findLongDurationSegments(list041_1, threshold);
                    if (null != collectFaultsModel) {
                        alarmLog.setLevel("1");
                        LocalDateTime localDateTime = collectFaultsModel.getLastTime().toInstant()
                                .atZone(ZoneId.systemDefault())
                                .toLocalDateTime();
                        alarmLog.setCreateTime(localDateTime);

                        Map<String, String> map041 = new HashMap<>();
                        map041.put(dataPointId041_1, collectFaultsModel.getValue());
                        alarmLog.setAlarmData(JSON.toJSONString(map041));

                        return true;
                    }
                } else {//如果不是多级，则根据报警级别判断
                    if (alarmConfiguration.getLevel().equals("2")) {
                        Long threshold2 = Long.valueOf(alarmConfiguration.getAlarmRecoveryTime());
                        CollectFaultsModel collectFaultsModel2 = findLongDurationSegments(list041_1, threshold2);
                        if (null != collectFaultsModel2) {
                            alarmLog.setLevel("2");
                            LocalDateTime localDateTime = collectFaultsModel2.getLastTime().toInstant()
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDateTime();
                            alarmLog.setCreateTime(localDateTime);

                            Map<String, String> map041 = new HashMap<>();
                            map041.put(dataPointId041_1, collectFaultsModel2.getValue());
                            alarmLog.setAlarmData(JSON.toJSONString(map041));

                            return true;
                        }
                    }
                    if (alarmConfiguration.getLevel().equals("1")) {
                        Long threshold = Long.valueOf(alarmConfiguration.getAlarmRecoveryTime());
                        CollectFaultsModel collectFaultsModel = findLongDurationSegments(list041_1, threshold);
                        if (null != collectFaultsModel) {
                            alarmLog.setLevel("1");
                            LocalDateTime localDateTime = collectFaultsModel.getLastTime().toInstant()
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDateTime();
                            alarmLog.setCreateTime(localDateTime);

                            Map<String, String> map041 = new HashMap<>();
                            map041.put(dataPointId041_1, collectFaultsModel.getValue());
                            alarmLog.setAlarmData(JSON.toJSONString(map041));

                            return true;
                        }
                    }
                }
                break;
        }

        return result;
    }

    public Date getTimeOfLastOneData(String metric) {
        Date lastTime = null;

        Date endTime = new Date();
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        deviceMetricsQuery.setPageSize(1);
        deviceMetricsQuery.setEndTime(endTime);
        deviceMetricsQuery.setStartTime(getTimeMinutesAgo(endTime, 60));
        deviceMetricsQuery.setMetric(metric);

        String index = getIndex(metric);
        List<DeviceMetricData> deviceMetricDataList = devRpcClient.queryDeviceMetrics(index, deviceMetricsQuery);

        if (!deviceMetricDataList.isEmpty()) {
            lastTime = deviceMetricDataList.get(0).getDateTime();
            log.info("最新一条数据的时间为：{}", lastTime);
        } else {
            log.info("查询范围内无数据");
        }

        return lastTime;
    }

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

    public static Date getTimeMinutesAgo(Date inputDate, Integer m) {
        long thirtyMinutesInMillis = m * 60 * 1000L;
        return new Date(inputDate.getTime() - thirtyMinutesInMillis);
    }

    public static Date getTimeSecondsAgo(Date inputDate, Integer s) {
        long thirtyMinutesInMillis = s * 1000L;
        return new Date(inputDate.getTime() - thirtyMinutesInMillis);
    }

    public static CollectFaultsModel findLongDurationSegments(List<DeviceMetricData> deviceMetricDataList, Long minute) {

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

                    //todo 这里跟报警检测有区别，没有判断生产状态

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

            //todo 这里跟报警检测有区别，没有判断生产状态

            collectFaultsModel = new CollectFaultsModel();
            collectFaultsModel.setLastTime(lastTime);
            collectFaultsModel.setValue(currentValue);
            return collectFaultsModel;

        }

        return collectFaultsModel;
    }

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
}