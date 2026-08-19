package com.goodyear.xiot.alarm.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmEnergyVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 报警记录表 服务类
 * </p>
 */
public interface AlarmLogService extends IService<AlarmLog> {

    int getGTYCount(AlarmLogVo logVo);

    Page<AlarmLog> pageGTYByDate(AlarmLogVo getLogVo, Page<AlarmLog> page);

    boolean updateInfo(AlarmLog alarmLog);

    AlarmLog getAlarmLog(Long alarmLogId);

    List<AlarmLog> getAlarmLogs(Integer status);

    /**
     * 报警统计
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 报警统计
     */
    Map<String, Object> alarmRtemCount(String startTime, String endTime);

    Map<String, Object> skuEnergyCount(String startTime, String endTime,int type );

    Page<XiotAlarmEnergyVo> skuEnergyList(String startTime, String endTime, String name,int current,int size);
}
