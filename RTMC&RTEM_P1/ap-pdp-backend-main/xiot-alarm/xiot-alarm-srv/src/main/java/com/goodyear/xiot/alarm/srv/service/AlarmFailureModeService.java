package com.goodyear.xiot.alarm.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.AlarmFailureModeVo;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmFailureMode;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * <p>
 * 故障模式表 服务类
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
public interface AlarmFailureModeService extends IService<AlarmFailureMode> {

    Page<AlarmFailureMode> pageByData(AlarmFailureModeVo failureModeVo, Page<AlarmFailureMode> page);

    Map<String, Object> getFailureModeStats(String sensorType, LocalDateTime startTime,LocalDateTime endTime);
}
