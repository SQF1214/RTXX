package com.goodyear.xiot.device.srv.store.job;

import com.goodyear.xiot.device.srv.entity.XiotDevOffline;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevOfflineService;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.entity.XiotDevOffline;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevOfflineService;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/1 17:03
 **/
@Component
@Slf4j
public class DeviceJob {
    @Resource
    private XiotDevDeviceMapper deviceMapper;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private XiotDevOfflineService offlineService;

    /**
     * 设备心跳检测定时任务
     * TODO: 2023/11/27  提交前注意检查开启定时修改设备状态
     */
  //  @Scheduled(cron = "0 0/2 * * * ? ")
 //   @SchedulerLock(name = "DeviceJob.deviceHeartJob")
    public void deviceHeartJob() {
        List<TimeData> timeData = deviceMapper.getAllDeviceHeart();
        List<Long> onLineToOffLineIdList = new ArrayList<>();
        List<Long> offLineToOnLineIdList = new ArrayList<>();
        for (TimeData data : timeData) {
            Object o = redisUtil.get(XiotDevConstant.getDeviceHeartTime(data.getTenantId() + "", data.getDeviceNo()));
            //未上报数据，将在线设备转为离线设备
            if (o == null) {
                if (data.getStatus().equals(DeviceConstant.ONLINE)) onLineToOffLineIdList.add(data.getId());
            } else {
                /***/
                Long timestamp = (Long) o;
                Long diffSeconds = TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis() - timestamp);
                if (data.getProdNo().equals("dzsc")) {
                    //电子水尺  y00000-Rtd 上报数据大于0时，心跳 35分钟 (2100s)来检测设备状态，数据等于小于0时，按照数据库规则判断
                    String y00000Rtd = deviceService.getY00000Rtd(data.getProdNo(), data.getDeviceNo(), String.valueOf(data.getTenantId()));
                    if (!y00000Rtd.equals("")) {
                        float f = Float.parseFloat(y00000Rtd);
                        if (f > 0.0f) {
                            if (data.getHeart() != 0 && data.getStatus().equals(DeviceConstant.OFFLINE) && 2100  > diffSeconds) {
                                offLineToOnLineIdList.add(data.getId());
                            }
                            if (data.getHeart() != 0 && data.getStatus().equals(DeviceConstant.ONLINE) && 2100 < diffSeconds) {
                                onLineToOffLineIdList.add(data.getId());
                            }
                        }else {
                            //有上报数据，但是比心跳间隔大，也将设备设置为离线
                            //设备状态为离线，上报时间间隔在心跳时间内：由离线转在线
                            if (data.getHeart() != 0 && data.getStatus().equals(DeviceConstant.OFFLINE) && data.getHeart() > diffSeconds) {
                                offLineToOnLineIdList.add(data.getId());
                            }
                            //设备状态为在线，上报事件间隔大于心跳时间：由在线转为离线
                            if (data.getHeart() != 0 && data.getStatus().equals(DeviceConstant.ONLINE) && data.getHeart() < diffSeconds) {
                                onLineToOffLineIdList.add(data.getId());
                            }
                        }
                    }
                }
                /***/
                else {
                    //有上报数据，但是比心跳间隔大，也将设备设置为离线
                    //设备状态为离线，上报时间间隔在心跳时间内：由离线转在线
                    if (data.getHeart() != 0 && data.getStatus().equals(DeviceConstant.OFFLINE) && data.getHeart() > diffSeconds) {
                        offLineToOnLineIdList.add(data.getId());
                    }
                    //设备状态为在线，上报事件间隔大于心跳时间：由在线转为离线
                    if (data.getHeart() != 0 && data.getStatus().equals(DeviceConstant.ONLINE) && data.getHeart() < diffSeconds) {
                        onLineToOffLineIdList.add(data.getId());
                    }
                }
            }
        }
        if (!onLineToOffLineIdList.isEmpty()) {
            log.info("设备在线转离线。。。");
            //更新设备状态
            deviceMapper.updateDevStatusByIds(DeviceConstant.OFFLINE, onLineToOffLineIdList);
            //在设备离线表中插入记录
            List<XiotDevOffline> offlineList = onLineToOffLineIdList.stream().map(e -> {
                XiotDevOffline xiotDevOffline = new XiotDevOffline();
                xiotDevOffline.setDevId(e);
                return xiotDevOffline;
            }).collect(Collectors.toList());
            offlineService.saveBatch(offlineList);
        }
        if (!offLineToOnLineIdList.isEmpty()) {
            log.info("设备离线转在线。。。");
            deviceMapper.updateDevStatusByIds(DeviceConstant.ONLINE, offLineToOnLineIdList);

        }
    }

    /**
     * 设备校时定时任务 每天凌晨开始执行校时工作
     */
  //  @Scheduled(cron = "0 0 0 * * ? ")
  //  @SchedulerLock(name = "DeviceJob.deviceTimingJob")
    public void deviceTimingJob() {
        deviceService.sendTimingCommand("自动校时", e -> log.debug("设备{}的定时校时指令发送成功", e.getDeviceNo()));
    }

    //   全部注释，暂时都使用 es自带的时间分组平均值统计

    /**
     * 设备平均值计算定时任务    -- 每小时进行计算
     *//*
    @Scheduled(cron = "0 1 * * * ? ")
    @SchedulerLock(name = "DeviceJob.computeHourAverage")
    public void computeHourAverage() {
        log.debug("进行每小时平均值计算。。。");
        List<XiotDevProdModelDto> list = prodModelMapper.getPage(Wrappers.<XiotDevProdModel>query().eq("prod.is_standard", DeviceConstant.IS_NOT_STANDARD).like("prodModel.prod_model", "\"storePolicy\":\"default-row\""));
        for (XiotDevProdModelDto prodModelDto : list) {
            String tenantId = prodModelDto.getTenantId() + "";
            BizContext.setTenantId(prodModelDto.getTenantId());
            //获取到上一个小时的时间进行筛选
            //将时间转换成整时
            LocalDateTime truncatedNow = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
            long end = truncatedNow.toInstant(ZoneOffset.of("+8")).toEpochMilli();
            long start = end - 60 * 60 * 1000L;
            SearchSourceBuilder searchBuilder = new SearchSourceBuilder();
            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
            queryBuilder.filter(QueryBuilders.rangeQuery(TIME_FIELD).lt(end).gte(start));
            searchBuilder.query(queryBuilder);
            String groupByDeviceNo = "group_by_deviceNo", groupByMetric = "group_by_metric", numValueAverage = "numValue_average";
            //需要设置size 默认是 10 不够，设置的大一点
            searchBuilder.aggregation(AggregationBuilders.terms(groupByDeviceNo).field("deviceNo").size(1000)
                    .subAggregation(AggregationBuilders.terms(groupByMetric).field("metric").size(10)
                            .subAggregation(AggregationBuilders.avg(numValueAverage).field("numValue"))));
            String esIndex = storageEngine.getPropMetric(tenantId, prodModelDto.getProdNo()) + "*";
            SearchResponse response = esUtil.search(esIndex, searchBuilder);
            Aggregations aggregations = response.getAggregations();
            List<XiotDeviceAverageRecord> hourAvgList = new ArrayList<>();
            for (Terms.Bucket groupByDevNoBucket : ((ParsedStringTerms) aggregations.get(groupByDeviceNo)).getBuckets()) {
                String deviceNo = groupByDevNoBucket.getKeyAsString();
                for (Terms.Bucket groupByMetricBucket : ((ParsedStringTerms) groupByDevNoBucket.getAggregations().get(groupByMetric)).getBuckets()) {
                    String sign = groupByMetricBucket.getKeyAsString();
                    ParsedAvg valueAverage = groupByMetricBucket.getAggregations().get(numValueAverage);
                    if (!"Infinity".equals(valueAverage.getValueAsString())) {
                        double average = valueAverage.getValue();
                        //获取到平均值之后开始插入数据
                        XiotDeviceAverageRecord averageRecord = new XiotDeviceAverageRecord();
                        averageRecord.setDevNo(deviceNo);
                        averageRecord.setSign(sign);
                        averageRecord.setAverageValue(average);
                        averageRecord.setType("hour");
                        averageRecord.setStartTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(start), ZoneOffset.systemDefault()));
                        averageRecord.setEndTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(end), ZoneOffset.systemDefault()));
                        hourAvgList.add(averageRecord);
                    }
                }
            }
            avgRecordService.saveBatch(hourAvgList);
        }
    }

    *//**
     * 设备平均值计算定时任务    -- 每天进行计算
     * 设置为凌晨五分钟 等待小时计算完成
     *//*
    @Scheduled(cron = "0 5 0 * * ? ")
    @SchedulerLock(name = "DeviceJob.computeDayAverage")
    public void computeDayAverage() {
        log.debug("进行每天平均值计算。。。");
        LocalDateTime end = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime start = end.minusDays(1);
        List<XiotAverageDto> hourAverage = avgRecordService.getAverageCompute(start, end, "hour");
        List<XiotDeviceAverageRecord> monthAvgList = new ArrayList<>();
        for (XiotAverageDto xiotAverageDto : hourAverage) {
            BizContext.setTenantId(xiotAverageDto.getTenantId());
            XiotDeviceAverageRecord averageRecord = new XiotDeviceAverageRecord();
            averageRecord.setDevNo(xiotAverageDto.getDevNo());
            averageRecord.setSign(xiotAverageDto.getSign());
            averageRecord.setAverageValue(xiotAverageDto.getAvgValue());
            averageRecord.setType("day");
            averageRecord.setStartTime(start);
            averageRecord.setEndTime(end);
            monthAvgList.add(averageRecord);
        }
        avgRecordService.saveBatch(monthAvgList);
    }

    *//**
     * 设备平均值计算定时任务    -- 每月1号进行计算
     * 设置为凌晨10分 等待月计算完成
     *//*
    @Scheduled(cron = "0 10 0 1 * ? ")
    @SchedulerLock(name = "DeviceJob.computeMonthAverage")
    public void computeMonthAverage() {
        log.debug("进行每月平均值计算。。。");
        LocalDateTime end = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime start = end.minusMonths(1);
        List<XiotAverageDto> hourAverage = avgRecordService.getAverageCompute(start, end, "day");
        List<XiotDeviceAverageRecord> monthAvgList = new ArrayList<>();
        for (XiotAverageDto xiotAverageDto : hourAverage) {
            BizContext.setTenantId(xiotAverageDto.getTenantId());
            XiotDeviceAverageRecord averageRecord = new XiotDeviceAverageRecord();
            averageRecord.setDevNo(xiotAverageDto.getDevNo());
            averageRecord.setSign(xiotAverageDto.getSign());
            averageRecord.setAverageValue(xiotAverageDto.getAvgValue());
            averageRecord.setType("month");
            averageRecord.setStartTime(start);
            averageRecord.setEndTime(end);
            monthAvgList.add(averageRecord);
        }
        avgRecordService.saveBatch(monthAvgList);

    }*/
}
