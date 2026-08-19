package com.goodyear.xiot.alarm.srv.job;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.constant.AlarmConfigurationType;
import com.goodyear.xiot.alarm.api.model.constant.AlarmMailTemplateEnum;
import com.goodyear.xiot.alarm.api.model.constant.AlarmOperateType;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.service.*;
import com.goodyear.xiot.base.dto.AlarmInfo;
import com.goodyear.xiot.device.api.model.dto.EquipmentConfigurationDto;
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
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 报警升级
 */
@Configuration
@EnableScheduling
@Slf4j
public class AlarmNoticeUpgradeJob {

    @Resource
    AlarmLogService alarmLogService;
    @Resource
    AlarmLogDetailsService alarmLogDetailsService;
    @Resource
    AlarmConfigurationService alarmConfigurationService;
    @Resource
    AlarmNoticeConfigurationService alarmNoticeConfigurationService;
    @Resource
    AlarmNoticeConfigurationDetailsService alarmNoticeConfigurationDetailsService;
    @Autowired // NOSONAR
    private StringRedisTemplate redisTemplate;
    @Autowired // NOSONAR
    private DevRpcClient devRpcClient;
    @Resource
    AlarmControlMapper alarmControlMapper;

    private static final String ALARM_NOTICE_UPGRADE_KEY_PREFIX = "alarmNoticeUpgrade_";

    @Scheduled(fixedRate=60000)
    private void noticeUpgrade(){
        log.info("AlarmNoticeUpgradeJob-开始");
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

                //根据停机模式报警控制信息，判断是否继续
                //根据subPartI获取设备信息
                EquipmentConfigurationDto equipmentConfigurationDto = devRpcClient.getEquipmentBySubPartId(alarmConfiguration.getSubPartId());
                if(null != equipmentConfigurationDto){
                    //获取报警控制信息
                    AlarmControl alarmControl = alarmControlMapper.selectOne(new LambdaQueryWrapper<AlarmControl>()
                            .eq(AlarmControl::getEquipmentName, equipmentConfigurationDto.getEquipmentName()));
                    if(null!=alarmControl && alarmControl.getStatus()){
                        log.info("当前设备<{}>为停机模式，不进行报警升级检测，报警配置信息为：{}",
                                equipmentConfigurationDto.getEquipmentName(),
                                JSON.toJSONString(alarmConfiguration));
                        continue;
                    }
                }

                //报警通知配置
                AlarmNoticeConfiguration noticeConfiguration = alarmNoticeConfigurationService.getById(alarmConfiguration.getNoticeConfigurationId());
                String businessType = noticeConfiguration.getNoticeConfigurationType();

                LocalDateTime createTime = alarmLog.getCreateTime();
                log.info("createTime:{}", createTime);
                log.info("now:{}", LocalDateTime.now());
                log.info("duration:{}", Duration.between(createTime, LocalDateTime.now()).toMinutes());
                Long noProdTime = 0L;
                try{
                    if("rtmc".equals(businessType)){
                        noProdTime = devRpcClient.getExtruderDownTimes(createTime, LocalDateTime.now());
                        if(null != noProdTime){
                            noProdTime = noProdTime/60;//转化为分钟
                        }
                    }
                }catch (Exception e) {
                    log.error(e.toString());
                }
                log.info("停产时长:{}", noProdTime);

                //获取Duration不为0的报警通知配置详情
                List<AlarmNoticeConfigurationDetails> alarmNoticeConfigurationDetailsList = alarmNoticeConfigurationDetailsService.list(
                        new LambdaQueryWrapper<AlarmNoticeConfigurationDetails>()
                                .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationId, alarmConfiguration.getNoticeConfigurationId())
                                .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsLevel, alarmLog.getLevel())
                                .ne(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsDuration, 0)
                );

                for(AlarmNoticeConfigurationDetails detail : alarmNoticeConfigurationDetailsList){
                    String noticeFlag = redisTemplate.opsForValue().get(ALARM_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_" + detail.getNoticeConfigurationDetailsId());
                    if(null == noticeFlag && Duration.between(createTime, LocalDateTime.now()).toMinutes() > detail.getNoticeConfigurationDetailsDuration() + noProdTime){
                        String[] roleArray = detail.getNoticeConfigurationDetailsRoles().split(",");
                        List<String> roleList = Arrays.asList(roleArray);
                        alarmLogDetailsService.sendEmail(alarmLog, businessType, roleList, false, alarmConfiguration.getName(),
                                AlarmMailTemplateEnum.UPGRADE.getTemplate(), detail.getNoticeConfigurationDetailsDuration());
                        redisTemplate.opsForValue().set(ALARM_NOTICE_UPGRADE_KEY_PREFIX + alarmLog.getAlarmLogId() + "_" + detail.getNoticeConfigurationDetailsId(), "1", 30, TimeUnit.DAYS);
                    }
                }
            } catch (Exception e) {
                log.error(e.toString());
            }
        }

        long endTimeLong = System.nanoTime();
        long durationLong = endTimeLong - startTimeLong;
        log.info("AlarmNoticeUpgradeJob-结束,执行时间: ({} ms)", String.format("%.3f", durationLong / 1_000_000.0));
    }
}
