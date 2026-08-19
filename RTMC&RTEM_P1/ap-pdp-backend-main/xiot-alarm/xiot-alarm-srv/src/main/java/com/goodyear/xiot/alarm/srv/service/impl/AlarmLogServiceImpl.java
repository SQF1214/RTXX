package com.goodyear.xiot.alarm.srv.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.constant.AlarmConfigurationType;
import com.goodyear.xiot.alarm.api.model.vo.*;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.mapper.AlarmLogMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.base.utils.TimeUtil;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.time.DateUtils;
import org.assertj.core.util.DateUtil;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 报警记录表 服务实现类
 * </p>
 */
@Service
public class AlarmLogServiceImpl extends ServiceImpl<AlarmLogMapper, AlarmLog> implements AlarmLogService {


    @Override
    public int getGTYCount(AlarmLogVo logVo) {
//        boolean b = !BizContext.getRoleList().contains(XiotSystemConstant.TENANT_ROLE);
//        Long userId = BizContext.getUserId();
//        int count = xiotAlarmLogMapper.getGTYCount(userId, b, level, status);
        return baseMapper.getGTYCount(logVo);
    }

    @Override
    public Page<AlarmLog> pageGTYByDate(AlarmLogVo currentLogVo, Page<AlarmLog> page) {
        if (currentLogVo.getStartTime() != null) {
            currentLogVo.setStartDateTime(currentLogVo.getStartTime().atStartOfDay());
        }
        if (currentLogVo.getEndTime() != null) {
            currentLogVo.setEndDateTime(currentLogVo.getEndTime().atTime(23, 59, 59));
        }

        Page<AlarmLog> xiotAlarmLogPage = baseMapper.selectPageByConditions(page, currentLogVo);
        List<AlarmLog> records = xiotAlarmLogPage.getRecords();

        // 3. 遍历记录，计算并设置格式化的时长
        for (AlarmLog log : records) {
            if (log.getCreateTime() != null && log.getUpdateTime() != null) {

//                Duration duration = Duration.between(log.getCreateTime(), log.getUpdateTime());
                log.setDuration(TimeUtil.formatDuration(log.getCreateTime(), log.getUpdateTime()));
            }
        }

        // 4. 返回包含了已格式化时长的分页对象
        return xiotAlarmLogPage;
    }

    @Override
    public boolean updateInfo(AlarmLog alarmLog) {
        LambdaUpdateWrapper<AlarmLog> alarmLogUpdateWrapper = new LambdaUpdateWrapper<>();
        alarmLogUpdateWrapper.eq(AlarmLog::getAlarmLogId, alarmLog.getAlarmLogId());
        boolean hasUpdate = false;
        if (alarmLog.getFailureModeId() != null) {
            alarmLogUpdateWrapper.set(AlarmLog::getFailureModeId, alarmLog.getFailureModeId());
            alarmLogUpdateWrapper.set(AlarmLog::getUpdateTime, LocalDateTime.now());
            hasUpdate = true;
        }
        String status = alarmLog.getStatus();
        if (status != null && Integer.parseInt(status) <= Integer.parseInt(AlarmBizConstant.ALARM_CLOSE_YES)) {
            alarmLogUpdateWrapper.set(AlarmLog::getStatus, alarmLog.getStatus());
            alarmLogUpdateWrapper.set(AlarmLog::getUpdateTime, LocalDateTime.now());
            hasUpdate = true;
        }

        if (!hasUpdate) {
            return true;
        }
        return baseMapper.update(null,alarmLogUpdateWrapper) >= 1;
    }

    @Override
    public AlarmLog getAlarmLog(Long alarmLogId) {
        return baseMapper.getAlarmLog(alarmLogId);
    }

    @Override
    public List<AlarmLog> getAlarmLogs(Integer status) {
        LambdaQueryWrapper<AlarmLog> alarmLogUpdateWrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            alarmLogUpdateWrapper.lt(AlarmLog::getStatus, status);
            return baseMapper.selectList(alarmLogUpdateWrapper);
        }
        return Collections.emptyList();
    }

    @Override
    public Map<String, Object> alarmRtemCount(String startTime, String endTime) {
     List<XiotAlarmRtemCountVo> xiotAlarmRtemCountVos = baseMapper.alarmRtemCount(startTime, endTime);
     int  total = 0;
     if(xiotAlarmRtemCountVos != null && xiotAlarmRtemCountVos.size() > 0) {
         for (XiotAlarmRtemCountVo xiotAlarmRtemCountVo : xiotAlarmRtemCountVos) {
             total += xiotAlarmRtemCountVo.getNum();
         }
     }
     Map<String, Object> map = new HashMap<>(2);
     map.put("rtemCount", xiotAlarmRtemCountVos);
     map.put("total", total);
     return map;
    }

    @Override
    public Map<String, Object> skuEnergyCount(String startTime, String endTime,int type) {
       List<Long> configIds = baseMapper.selectConfigIdByConfigType(AlarmConfigurationType.sku.getCode());
        List<AlarmLog> alarmLogs = baseMapper.selectList(new LambdaQueryWrapper<AlarmLog>()
                .in(AlarmLog::getAlarmConId, configIds)
                .between(StringUtils.isNotEmpty(startTime),AlarmLog::getCreateTime, startTime, endTime));
        Map<String, Object> map = new HashMap<>();
        if(alarmLogs != null && alarmLogs.size() > 0) {
            // type=1 按日分组统计告警数量
            if(type == 1) {
                Map<String, Integer> dailyCount = new HashMap<>();
                for (AlarmLog alarmLog : alarmLogs) {
                    LocalDateTime createTime = alarmLog.getCreateTime();
                    if (createTime != null) {
                        // yyyy-MM-dd
                        String dateKey = createTime.toLocalDate().toString();
                        dailyCount.put(dateKey, dailyCount.getOrDefault(dateKey, 0) + 1);
                    }
                }
                // 按日期排序
                Map<String, Integer> sortedDailyCount = dailyCount.entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                Map.Entry::getValue,
                                (e1, e2) -> e1,
                                LinkedHashMap::new
                        ));
                map.put("countData", sortedDailyCount);
            }
            // type=2 按周分组统计告警数量(一年中的第几周)
            if(type == 2) {
                Map<String, Integer> weeklyCount = new HashMap<>();
                for (AlarmLog alarmLog : alarmLogs) {
                    LocalDateTime createTime = alarmLog.getCreateTime();
                    if (createTime != null) {
                        String year = String.valueOf(createTime.getYear());
                        String weekOfYear = String.valueOf(createTime.getDayOfYear() / 7 + 1);
                        String weekKey = year + "-W" + weekOfYear;
                        weeklyCount.put(weekKey, weeklyCount.getOrDefault(weekKey, 0) + 1);
                    }
                }
                map.put("countData", weeklyCount);
            }
            // type=3 按月分组统计告警数量
            if(type == 3) {
                Map<String, Integer> monthlyCount = new HashMap<>();
                for (AlarmLog alarmLog : alarmLogs) {
                    LocalDateTime createTime = alarmLog.getCreateTime();
                    if (createTime != null) {
                        String monthKey = createTime.getYear() + "-" + String.format("%02d", createTime.getMonthValue());
                        monthlyCount.put(monthKey, monthlyCount.getOrDefault(monthKey, 0) + 1);
                    }
                }
                // 按日期排序
                Map<String, Integer> sortedDailyCount = monthlyCount.entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                Map.Entry::getValue,
                                (e1, e2) -> e1,
                                LinkedHashMap::new
                        ));
                map.put("countData", sortedDailyCount);
            }
            // type=4 按
            if(type == 4) {
                Map<String, Integer> skuCount = new HashMap<>();
                for (AlarmLog alarmLog : alarmLogs) {
                    String alarmData = alarmLog.getAlarmData();
                    if (StringUtils.isNotEmpty(alarmData)) {
                        // 解析JSON字符串，提取sku值
                        XiotAlarmLogDataVo xiotAlarmLogDataVo = JSON.parseObject(alarmData, XiotAlarmLogDataVo.class);
                        skuCount.put(xiotAlarmLogDataVo.getSku(), skuCount.getOrDefault(xiotAlarmLogDataVo.getSku(), 0) + 1);
                    }
                }
                // 获取top5
                Map<String, Integer> top5SkuCount = skuCount.entrySet().stream()
                        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                        .limit(5)
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                Map.Entry::getValue,
                                (e1, e2) -> e1,
                                LinkedHashMap::new
                        ));

                map.put("skuCount", top5SkuCount);
            }
        }
        return map;
    }

    @Override
    public Page<XiotAlarmEnergyVo> skuEnergyList(String startTime, String endTime, String name,int current,int size) {
        List<Long> configIds = baseMapper.selectConfigIdByConfigType(AlarmConfigurationType.sku.getCode());
        Page<AlarmLog> page = new Page<>(current, size);
        Page<AlarmLog> alarmLogs = baseMapper.selectPage(page,new LambdaQueryWrapper<AlarmLog>()
                .in(AlarmLog::getAlarmConId, configIds)
                        .like(StringUtils.isNotEmpty(name),AlarmLog::getAlarmData, name)
                .between(StringUtils.isNotEmpty(startTime),AlarmLog::getCreateTime, startTime, endTime)
                .orderByDesc(AlarmLog::getCreateTime)
        );
        Page<XiotAlarmEnergyVo> xiotAlarmEnergyPage = new Page<>();
        xiotAlarmEnergyPage.setCurrent(current);
        xiotAlarmEnergyPage.setSize(size);
        if(alarmLogs != null && alarmLogs.getRecords() != null && alarmLogs.getRecords().size() > 0) {
            List<XiotAlarmEnergyVo> xiotAlarmEnergyVos = new ArrayList<>();
                    for(AlarmLog alarmLog : alarmLogs.getRecords()){
                        XiotAlarmEnergyVo xiotAlarmEnergyVo = new XiotAlarmEnergyVo();
                        if (StringUtils.isNotEmpty(alarmLog.getAlarmData())) {
                            // 解析JSON字符串，提取sku值
                            XiotAlarmLogDataVo xiotAlarmLogDataVo = JSON.parseObject(alarmLog.getAlarmData(), XiotAlarmLogDataVo.class);
                            xiotAlarmEnergyVo.setPotNumber(xiotAlarmLogDataVo.getPotNumber());
                            xiotAlarmEnergyVo.setCurrentEnergy(xiotAlarmLogDataVo.getCurrentEnergy());
                            xiotAlarmEnergyVo.setAvgEnergy(xiotAlarmLogDataVo.getAvgEnergy());
                            xiotAlarmEnergyVo.setSku(xiotAlarmLogDataVo.getSku());
                        }
                        //时分秒
                        xiotAlarmEnergyVo.setTime(alarmLog.getCreateTime().toLocalTime().toString());
                        xiotAlarmEnergyVo.setDay(alarmLog.getCreateTime().toLocalDate().toString());
                        xiotAlarmEnergyVos.add(xiotAlarmEnergyVo);
                    };
                    // 按时间排序
            xiotAlarmEnergyPage.setRecords(xiotAlarmEnergyVos);
            xiotAlarmEnergyPage.setTotal(alarmLogs.getTotal());

        }
        return xiotAlarmEnergyPage;
    }

}
