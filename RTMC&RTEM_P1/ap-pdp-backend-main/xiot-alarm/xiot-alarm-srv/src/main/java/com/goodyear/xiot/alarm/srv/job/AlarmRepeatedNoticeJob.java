package com.goodyear.xiot.alarm.srv.job;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.constant.AlarmConfigurationType;
import com.goodyear.xiot.alarm.api.model.constant.AlarmMailTemplateEnum;
import com.goodyear.xiot.alarm.api.model.constant.AlarmOperateType;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfiguration;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfigurationDetails;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.entity.AlarmLogDetails;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.base.dto.AlarmInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 报警重复通知
 */
@Configuration
@EnableScheduling
@Slf4j
public class AlarmRepeatedNoticeJob {

    @Resource
    AlarmLogService alarmLogService;
    @Resource
    AlarmLogDetailsService alarmLogDetailsService;
    @Resource
    AlarmConfigurationService alarmConfigurationService;
    @Resource
    AlarmConfigurationDetailsService alarmConfigurationDetailsService;
    @Autowired // NOSONAR
    private StringRedisTemplate redisTemplate;
    @Autowired // NOSONAR
    private DevRpcClient devRpcClient;

    private static final String ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX = "alarmRepeatedNotice_";

    //todo 这个功能暂时关闭，所以这里先注释
//    @Scheduled(fixedRate=60000)
    private void repeatedNotice(){
        log.info("AlarmRepeatedNoticeJob-开始");
        long startTimeLong = System.nanoTime();

        List<String> statusList = new ArrayList<>();
        statusList.add(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);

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

                //获取报警配置详情
                List<AlarmConfigurationDetails> alarmConfigurationDetailsList = alarmConfigurationDetailsService.list(
                        new LambdaQueryWrapper<AlarmConfigurationDetails>()
                                .eq(AlarmConfigurationDetails::getAlarmConId, alarmConfiguration.getAlarmConId()));
                String dataPointId = alarmConfigurationDetailsList.get(0).getDataPointId();
                String businessType = getBusinessType(dataPointId);

                Integer alarmNoticeUpgradeSho = 0;
                Integer alarmNoticeUpgradeHpt = 0;
                Integer alarmNoticeUpgradeMu = 0;
                Integer alarmNoticeUpgradePlant = 0;
                if("rtmc".equals(businessType)){
                    alarmNoticeUpgradeSho = 5;
                    alarmNoticeUpgradeHpt = 10;
                    alarmNoticeUpgradeMu = 20;
                    alarmNoticeUpgradePlant = 30;
                }else{
                    log.info("检测到该报警不属于rtmc，不做报警重复通知");
                    continue;
                }

                //获取发送标记
                String shoFlag = redisTemplate.opsForValue().get(ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_sho");
                String hptFlag = redisTemplate.opsForValue().get(ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_hpt");
                String muFlag = redisTemplate.opsForValue().get(ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_mu");
                String plantFlag = redisTemplate.opsForValue().get(ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_plant");

                //获取报警产生详情
                AlarmLogDetails alarmLogDetails = alarmLogDetailsService.getOne(new LambdaQueryWrapper<AlarmLogDetails>()
                        .eq(AlarmLogDetails::getAlarmLogId, alarmLog.getAlarmLogId())
                        .eq(AlarmLogDetails::getProcess, String.valueOf(AlarmOperateType.CREATE.getCode())));
                LocalDateTime createTime = alarmLogDetails.getCreateTime();

                if(null == shoFlag && Duration.between(createTime, LocalDateTime.now()).toMinutes() > alarmNoticeUpgradeSho){
                    List<String> roleList = new ArrayList<>();
                    roleList.add(businessType + "sho");
                    alarmLogDetailsService.sendEmail(alarmLog, businessType, roleList, false, alarmConfiguration.getName(),
                            AlarmMailTemplateEnum.UPGRADE.getTemplate(), alarmNoticeUpgradeSho);
                    redisTemplate.opsForValue().set(ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_sho", "1", 30, TimeUnit.DAYS);
                }

                if(null == hptFlag && Duration.between(createTime, LocalDateTime.now()).toMinutes() > alarmNoticeUpgradeHpt){
                    List<String> roleList = new ArrayList<>();
                    roleList.add(businessType + "sho");
                    roleList.add(businessType + "hpt");
                    alarmLogDetailsService.sendEmail(alarmLog, businessType, roleList, false, alarmConfiguration.getName(),
                            AlarmMailTemplateEnum.UPGRADE.getTemplate(), alarmNoticeUpgradeHpt);
                    redisTemplate.opsForValue().set(ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_hpt", "1", 30, TimeUnit.DAYS);
                }

                if(null == muFlag && Duration.between(createTime, LocalDateTime.now()).toMinutes() > alarmNoticeUpgradeMu){
                    List<String> roleList = new ArrayList<>();
                    roleList.add(businessType + "sho");
                    roleList.add(businessType + "hpt");
                    roleList.add(businessType + "mu");
                    alarmLogDetailsService.sendEmail(alarmLog, businessType, roleList, false, alarmConfiguration.getName(),
                            AlarmMailTemplateEnum.UPGRADE.getTemplate(), alarmNoticeUpgradeMu);
                    redisTemplate.opsForValue().set(ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_mu", "1", 30, TimeUnit.DAYS);
                }

                if(null == plantFlag && Duration.between(createTime, LocalDateTime.now()).toMinutes() > alarmNoticeUpgradePlant){
                    List<String> roleList = new ArrayList<>();
                    roleList.add(businessType + "sho");
                    roleList.add(businessType + "mu");
                    roleList.add(businessType + "plant");
                    alarmLogDetailsService.sendEmail(alarmLog, businessType, roleList, false, alarmConfiguration.getName(),
                            AlarmMailTemplateEnum.UPGRADE.getTemplate(), alarmNoticeUpgradePlant);
                    redisTemplate.opsForValue().set(ALARM_REPEATED_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_plant", "1", 30, TimeUnit.DAYS);
                }

            } catch (Exception e) {
                log.error(e.toString());
            }
        }

        long endTimeLong = System.nanoTime();
        long durationLong = endTimeLong - startTimeLong;
        log.info("AlarmRepeatedNoticeJob-结束,执行时间: ({} ms)", String.format("%.3f", durationLong / 1_000_000.0));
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
}
