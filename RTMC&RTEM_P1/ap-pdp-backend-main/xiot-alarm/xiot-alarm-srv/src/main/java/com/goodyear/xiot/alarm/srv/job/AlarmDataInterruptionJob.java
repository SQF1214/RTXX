package com.goodyear.xiot.alarm.srv.job;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.client.SystemRpcClient;
import com.goodyear.xiot.alarm.srv.entity.AlarmControl;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricsQuery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import javax.annotation.Resource;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * @author : TT
 * @date : 2025-08-04
 * @description :
 **/
@Configuration
@EnableScheduling
@Slf4j
public class AlarmDataInterruptionJob {

    @Autowired // NOSONAR
    DevRpcClient devRpcClient;
    @Autowired // NOSONAR
    private StringRedisTemplate redisTemplate;
    @Autowired // NOSONAR
    private SystemRpcClient systemRpcClient;
    @Resource
    AlarmControlMapper alarmControlMapper;

    private static final String DATA_INTERRUPTION = "dataInterruption";

    @Scheduled(cron = "0 */1 * * * ?")
    private void dataInterruption(){
        log.info("AlarmDataInterruptionJob-开始");
        long startTimeLong = System.nanoTime();

        Date lastDataTime = getTimeOfLastOneData("P-E-3-PH-1");
        log.info("时间：{}", lastDataTime);

        Date startTime = getTimeMinutesAgo(new Date(), 20);

        if(null == lastDataTime || lastDataTime.before(startTime)){
            log.info("检测到数据延迟，最新数据时间：{}", lastDataTime);

            //停机模式时，不产生报警
            //获取报警控制信息
            AlarmControl alarmControl = alarmControlMapper.selectOne(new LambdaQueryWrapper<AlarmControl>()
                    .eq(AlarmControl::getEquipmentName, "EXTRU03"));
            if(alarmControl.getStatus()){
                log.info("当前设备<EXTRU03>为停机模式，不进行报警检测");
                return;
            }

            String dataInterruption = redisTemplate.opsForValue().get(DATA_INTERRUPTION);
            if(null == dataInterruption || "0".equals(dataInterruption)){
                log.info("发送报警通知");
                //发送通知
                systemRpcClient.sendSimpleByRole("data_interruption", "数据中断报警",
                        "【数据中断报警】\r\n我们目前正在经历一个意外的数据延迟，我们的团队正在积极研究解决方案，请您耐心等待。");

                log.info("修改标记为1");
                redisTemplate.opsForValue().set(DATA_INTERRUPTION, "1");
            }

        }else{
            String dataInterruption = redisTemplate.opsForValue().get(DATA_INTERRUPTION);
            if(null == dataInterruption || "1".equals(dataInterruption)){
                log.info("发送恢复通知");
                //发送恢复通知
                systemRpcClient.sendSimpleByRole("data_interruption", "数据中断报警恢复",
                        "【数据中断报警恢复】\r\n数据延迟问题已修复，感谢您的耐心等待。");

                log.info("修改标记为0");
                redisTemplate.opsForValue().set(DATA_INTERRUPTION, "0");
            }

        }

        long endTimeLong = System.nanoTime();
        long durationLong = endTimeLong - startTimeLong;
        log.info("AlarmDataInterruptionJob-结束,执行时间: ({} ms)", String.format("%.3f", durationLong / 1_000_000.0));
    }

    public Date getTimeOfLastOneData(String metric) {
        Date lastTime = null;

        Date endTime = new Date();
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        deviceMetricsQuery.setPageSize(1);
        deviceMetricsQuery.setEndTime(endTime);
        deviceMetricsQuery.setStartTime(getTimeMinutesAgo(endTime, 60));
        deviceMetricsQuery.setMetric(metric);
        List<DeviceMetricData> deviceMetricDataList = devRpcClient.queryDeviceMetrics("device_metrics", deviceMetricsQuery);

        if (!deviceMetricDataList.isEmpty()) {
            lastTime = deviceMetricDataList.get(0).getDateTime();
            log.info("最新一条数据的时间为：{}", lastTime);
        } else {
            log.info("查询范围内无数据");
        }

        return lastTime;
    }

    public static Date getTimeMinutesAgo(Date inputDate, Integer m) {
        long thirtyMinutesInMillis = m * 60 * 1000L;
        return new Date(inputDate.getTime() - thirtyMinutesInMillis);
    }
}
