package com.goodyear.xiot.alarm.srv.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.constant.*;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.client.SystemRpcClient;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.mapper.AlarmLogDetailsMapper;
import com.goodyear.xiot.alarm.srv.service.*;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.dto.AlarmInfo;
import com.goodyear.xiot.base.utils.TimeUtil;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

import com.goodyear.xiot.device.api.model.vo.SyncSnapshotVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;

/**
 * <p>
 * 报警记录详情表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2025-07-24
 */
@Slf4j
@Service
public class AlarmLogDetailsServiceImpl extends ServiceImpl<AlarmLogDetailsMapper, AlarmLogDetails> implements AlarmLogDetailsService {

    @Resource
    private AlarmLogService alarmLogService;
    @Resource
    AlarmConfigurationService alarmConfigurationService;
    @Resource
    AlarmConfigurationDetailsService alarmConfigurationDetailsService;
    @Resource
    AlarmNoticeConfigurationService alarmNoticeConfigurationService;
    @Resource
    AlarmNoticeConfigurationDetailsService alarmNoticeConfigurationDetailsService;
    @Autowired // NOSONAR
    private SystemRpcClient systemRpcClient;
    @Autowired // NOSONAR
    private DevRpcClient devRpcClient;

    @Override
    public List<AlarmLogDetails> detailGTY(Long alarmLogId) {
        List<AlarmLogDetails> details = Optional.ofNullable(baseMapper.selectListById(alarmLogId))
            .orElse(Collections.emptyList());
        if (details.isEmpty()) {
            return details;
        }

        Map<Integer, AlarmLogDetails> processMap = new HashMap<>();
        Set<Long> userIds = new HashSet<>();

        for (AlarmLogDetails dto : details) {
            // 解析图片列表
            String url = dto.getPictureUrl();
            if (StringUtils.hasText(url)) {
                try {
                    List<Map<String, String>> pictureList = JSON.parseObject(
                        url,
                        new TypeReference<List<Map<String, String>>>() {}
                    );
                    dto.setPictureUrlList(pictureList);
                } catch (Exception e) {
                    log.warn("图片URL解析失败，原始值: [{}], 错误: {}", url, e.getMessage());
                    dto.setPictureUrlList(Collections.emptyList());
                }
            };

            // 收集 userId
            if (dto.getUserId() != null) {
                userIds.add(dto.getUserId());
            }

            // 缓存首次出现的流程节点
            Integer process = dto.getProcess();
            if (process != null && !processMap.containsKey(process)) {
                processMap.put(process, dto);
            }
        }

        for (AlarmLogDetails dto : details) {
            // 计算阶段时长
            Integer current = dto.getProcess();
            if (current != null && current > 1) {
                AlarmLogDetails prev = processMap.get(current - 1);
                if (prev != null && prev.getCreateTime() != null && dto.getCreateTime() != null) {
                    dto.setDuration(TimeUtil.formatDuration(prev.getCreateTime(), dto.getCreateTime()));
                    dto.setDurationSeconds(Duration.between(prev.getCreateTime(), dto.getCreateTime()).getSeconds());
                }
            }
            dto.setDuration(null);
            dto.setDurationSeconds(null);
        }

        return details;
    }


    @Override
    public String addDetails(AlarmLogDetails logDetail) {
        logDetail.setCreateTime(LocalDateTime.now());
        log.info("添加明细入参: {}",logDetail);
        // 设置 process & 描述
        AlarmOperateType operateType = AlarmOperateType.fromCode(Integer.parseInt(logDetail.getOperate()));
        int process = operateType.getCode();
        logDetail.setProcess(process);
        logDetail.setOperate(operateType.getDescription());

        // 检查前置状态是否存在
        if (process > AlarmOperateType.CREATE.getCode()){
            LambdaQueryWrapper<AlarmLogDetails> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AlarmLogDetails::getAlarmLogId, logDetail.getAlarmLogId());
            queryWrapper.eq(AlarmLogDetails::getProcess, AlarmOperateType.CREATE.getCode());
            int existingCount = baseMapper.selectCount(queryWrapper);
            if (existingCount == 0){
                return "暂未产生报警";
            }
        }
        // 检查当前状态是否存在
        LambdaQueryWrapper<AlarmLogDetails> queryCurrentWrapper = new LambdaQueryWrapper<>();
        queryCurrentWrapper.eq(AlarmLogDetails::getAlarmLogId, logDetail.getAlarmLogId());
        queryCurrentWrapper.eq(AlarmLogDetails::getProcess,process);
        int isExist = baseMapper.selectCount(queryCurrentWrapper);
        if (isExist >= 1){
            return "重复记录";
        }

        AlarmLog alarmLog = alarmLogService.getById(logDetail.getAlarmLogId());
        log.info("新增报警明细信息: {}",logDetail);
        // 回显用户名称
        if(logDetail.getUserId() != null) {
            try {
                Map<Long, String> userMap = systemRpcClient.getUserIdUsernameMap(
                        Collections.singletonList(logDetail.getUserId()));
                logDetail.setUserName(userMap.get(logDetail.getUserId()));
                alarmLog.setUserId(logDetail.getUserId());
                alarmLog.setUserName(userMap.get(logDetail.getUserId()));
            }
            catch (Exception e) {
                log.error("获取用户失败: {}", e.getMessage());
            }
        }
        // 插入明细记录
        baseMapper.insert(logDetail);

        // 更新主表状态
        alarmLog.setAlarmLogId(logDetail.getAlarmLogId());
        String statusByProcess = getStatusByProcess(process);
        alarmLog.setStatus(statusByProcess);
        alarmLog.setFailureModeId(logDetail.getFailureModeId());
        alarmLog.setUpdateTime(logDetail.getCreateTime());
        log.info("更新报警主表信息: {}",alarmLog);
        alarmLogService.updateById(alarmLog);

        //获取报警配置
        AlarmConfiguration alarmConfiguration = alarmConfigurationService.getById(alarmLog.getAlarmConId());
        if(null != alarmConfiguration){
            //报警通知配置
            AlarmNoticeConfiguration noticeConfiguration = alarmNoticeConfigurationService.getById(alarmConfiguration.getNoticeConfigurationId());
            //获取Duration为0的报警通知配置详情
            AlarmNoticeConfigurationDetails detail = alarmNoticeConfigurationDetailsService.getOne(
                    new LambdaQueryWrapper<AlarmNoticeConfigurationDetails>()
                            .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationId, alarmConfiguration.getNoticeConfigurationId())
                            .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsLevel, alarmLog.getLevel())
                            .eq(AlarmNoticeConfigurationDetails::getNoticeConfigurationDetailsDuration, 0)
            );

            String[] roleArray = detail.getNoticeConfigurationDetailsRoles().split(",");
            List<String> roleList = new ArrayList<>(Arrays.asList(roleArray));
            if(null != logDetail.getIsCancelAlarm() && logDetail.getIsCancelAlarm()){
                roleList.add(noticeConfiguration.getNoticeConfigurationType() + "mu");
            }

            //根据操作类型获取模版
            String mailTemplate = "";
            switch (operateType) {
                case CREATE:
                    mailTemplate = AlarmMailTemplateEnum.NEW_BASIC.getTemplate();
                    sendEmail(alarmLog, noticeConfiguration.getNoticeConfigurationType(), roleList, true,
                            alarmConfiguration.getName(), mailTemplate, detail.getNoticeConfigurationDetailsDuration());
                    break;
                case RECOVER:
                    mailTemplate = AlarmMailTemplateEnum.RECOVERY.getTemplate();

                    //生成故障快照(sku和振动不生成故障快照)
                    if(!alarmConfiguration.getType().equals(AlarmConfigurationType.sku.getCode()) &&
                            !alarmConfiguration.getType().equals(AlarmConfigurationType.vibration.getCode())){
                        //故障快照主表
                        SyncSnapshotVo syncSnapshotVo = new SyncSnapshotVo();
                        syncSnapshotVo.setAlarmLogId(alarmLog.getAlarmLogId());
                        syncSnapshotVo.setSnapshotName(alarmConfiguration.getName() + "(" + alarmLog.getAlarmLogId() + ")");
                        syncSnapshotVo.setSnapshotType(0);
                        Date startTime = Date.from(alarmLog.getCreateTime().atZone(ZoneId.systemDefault()).toInstant());
                        syncSnapshotVo.setStartTime(getTimeMinutesAgo(startTime, 20));
                        Date endTime = Date.from(alarmLog.getRecoveryTime().atZone(ZoneId.systemDefault()).toInstant());
                        syncSnapshotVo.setEndTime(endTime);

                        //获取报警配置详情
                        List<AlarmConfigurationDetails> alarmConfigurationDetailsList = alarmConfigurationDetailsService.list(
                                new LambdaQueryWrapper<AlarmConfigurationDetails>()
                                        .eq(AlarmConfigurationDetails::getAlarmConId, alarmConfiguration.getAlarmConId()));

                        //故障快照子表
                        List<SyncSnapshotVo.SyncDetailDto> syncDetailDtoList = new ArrayList<>();
                        for(AlarmConfigurationDetails alarmConfigurationDetails: alarmConfigurationDetailsList){
                            SyncSnapshotVo.SyncDetailDto syncDetailDto = new SyncSnapshotVo.SyncDetailDto();
                            syncDetailDto.setAlarmConId(alarmConfigurationDetails.getAlarmConId());
                            syncDetailDto.setSubPartId(alarmConfiguration.getSubPartId());
                            syncDetailDto.setSensorId(alarmConfigurationDetails.getSensorId());
                            syncDetailDto.setDataPointId(alarmConfigurationDetails.getDataPointId());
                            syncDetailDtoList.add(syncDetailDto);
                        }
                        syncSnapshotVo.setDetails(syncDetailDtoList);

                        //添加故障快照
                        devRpcClient.syncSnapshot(syncSnapshotVo);
                    }

                    sendEmail(alarmLog, noticeConfiguration.getNoticeConfigurationType(), roleList, true,
                            alarmConfiguration.getName(), mailTemplate, detail.getNoticeConfigurationDetailsDuration());
                    break;
                case CLOSE:
                    mailTemplate = AlarmMailTemplateEnum.CLOSE.getTemplate();
                    sendEmail(alarmLog, noticeConfiguration.getNoticeConfigurationType(), roleList, true,
                            alarmConfiguration.getName(), mailTemplate, detail.getNoticeConfigurationDetailsDuration());
                    break;
            }
        }

        return "添加成功";
    }



    @Override
    public AlarmInfo buildInfo(Long alarmLogId) {
        AlarmLog alarmLog = alarmLogService.getAlarmLog(alarmLogId);
        List<AlarmLogDetails> details = detailGTY(alarmLogId);

        // 所有字符串初始化为空串，防止 null
        String handler = "", handleDesc = "", closer = "", closeReason = "", closeDesc = "";
        LocalDateTime handleTime = null, closeTime = null;

        List<AlarmInfo.HandleComment> handleComments = new ArrayList<>();

        for (AlarmLogDetails detail : details) {
            AlarmInfo.HandleComment comment = new AlarmInfo.HandleComment();
            // 用户名判空处理
            String username = detail.getUserName();
            comment.setAuthor(StringUtils.hasText(username) ? username : "");
            comment.setTime(TimeUtil.format(detail.getCreateTime(), null));
            // 描述判空处理
            String description = detail.getDescription();
            comment.setContent(StringUtils.hasText(description) ? description : "");
            handleComments.add(comment);

            if (detail.getProcess() != null) {
                AlarmOperateType operateType = AlarmOperateType.fromCode(detail.getProcess());
                switch (operateType) {
                    case HANDLE:
                        handler = StringUtils.hasText(detail.getUserName()) ? detail.getUserName() : "";
                        handleTime = detail.getCreateTime();
                        handleDesc = StringUtils.hasText(detail.getDescription()) ? detail.getDescription() : "";
                        break;
                    case CLOSE:
                        closer = StringUtils.hasText(detail.getUserName()) ? detail.getUserName() : "";
                        closeTime = detail.getCreateTime();
                        closeReason = StringUtils.hasText(detail.getFailureModeName()) ? detail.getFailureModeName() : "";
                        closeDesc = StringUtils.hasText(detail.getDescription()) ? detail.getDescription() : "";
                        break;
                    default:
                        break;
                }
            }
        }

        String level = alarmLog.getLevel();
        level = "1".equals(level) ? "一般" : "严重";

        return AlarmInfo.builder()
            .title(defaultIfNull(alarmLog.getAlarmName()))
            .level(level)
            .equipment(defaultIfNull(alarmLog.getEquipmentName()))
            .part(defaultIfNull(alarmLog.getEquipmentPartName()))
            .subPart(defaultIfNull(alarmLog.getSubPartName()))
            .triggerTime(TimeUtil.format(alarmLog.getCreateTime(), null))
            .triggerCondition(defaultIfNull(alarmLog.getAlarmData()))
            .threshold(defaultIfNull(alarmLog.getDescription()))
            .recoveryTime(TimeUtil.format(alarmLog.getRecoveryTime(), null))
            .handler(handler)
            .handleTime(TimeUtil.format(handleTime, null))
            .handleDescription(handleDesc)
            .comments(handleComments)
            .closer(closer)
            .closeReason(closeReason)
            .closeTime(TimeUtil.format(closeTime, null))
            .closeDescription(closeDesc)
            .build();
    }

    @Override
    public AlarmInfo buildInfo(Long alarmLogId, Integer duration) {

        AlarmInfo alarmInfo = buildInfo(alarmLogId);

        if(null != duration){
            String durationStr = null;
            if(duration > 60){
                durationStr = duration/60 + "小时";
            }else {
                durationStr = duration + "分钟";
            }
            alarmInfo.setDuration(durationStr);
        }

        return alarmInfo;
    }

    @Override
    public void sendEmail(AlarmLog alarmLog, String businessType, List<String> roleList,
                          Boolean includeHistoricalReceivers, String subject, String template, Integer duration){
        AlarmInfo alarmInfo;
        if(null != duration){
            alarmInfo = buildInfo(alarmLog.getAlarmLogId(), duration);
        }else {
            alarmInfo = buildInfo(alarmLog.getAlarmLogId());
        }

        systemRpcClient.sendEmailByBusinessTypeAndRole(businessType, roleList, alarmLog.getAlarmLogId().toString(),
                includeHistoricalReceivers, subject, template, alarmInfo);
    }

    private String defaultIfNull(String value) {
        return StringUtils.hasText(value) ? value : "";
    }

    @Override
    public boolean updateDetails(AlarmLogDetails logDetails) {
        LambdaUpdateWrapper<AlarmLogDetails> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AlarmLogDetails::getId, logDetails.getId());

        boolean hasUpdate = buildUpdateWrapper(updateWrapper, logDetails);
        if (!hasUpdate) {
            return true;
        }

        return baseMapper.update(null, updateWrapper) >= 1;
    }

    private boolean buildUpdateWrapper(LambdaUpdateWrapper<AlarmLogDetails> wrapper, AlarmLogDetails logDetails) {
        boolean hasUpdate = false;

        if (StringUtils.hasText(logDetails.getPictureUrl())) {
            wrapper.set(AlarmLogDetails::getPictureUrl, logDetails.getPictureUrl());
            hasUpdate = true;
        }
        if (StringUtils.hasText(logDetails.getDescription())) {
            wrapper.set(AlarmLogDetails::getDescription, logDetails.getDescription());
            hasUpdate = true;
        }
        if (StringUtils.hasText(logDetails.getUserName())) {
            wrapper.set(AlarmLogDetails::getUserName, logDetails.getUserName());
            hasUpdate = true;
        }
        String operate = logDetails.getOperate();
        if (StringUtils.hasText(operate)) {
            wrapper.set(AlarmLogDetails::getProcess, operate);

            AlarmOperateType operateType = AlarmOperateType.fromCode(Integer.parseInt(operate));
            wrapper.set(AlarmLogDetails::getOperate, operateType.getDescription());
            hasUpdate = true;
        }
        return hasUpdate;
    }

    private String getStatusByProcess(Integer process) {
        switch (process) {
            case 1: return AlarmBizConstant.ALARM_CONFIRMED_GTY_NO;
            case 2: return AlarmBizConstant.ALARM_CONFIRMED_GTY_YES;
            case 3: return null; // 处置不更新主表状态
            case 4: return AlarmBizConstant.ALARM_CLOSE_NO;
            case 5: return AlarmBizConstant.ALARM_CLOSE_YES;
            default: return null;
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

}
