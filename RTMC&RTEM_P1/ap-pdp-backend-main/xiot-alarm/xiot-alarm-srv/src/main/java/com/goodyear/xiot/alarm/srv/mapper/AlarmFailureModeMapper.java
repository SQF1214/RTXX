package com.goodyear.xiot.alarm.srv.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.AlarmFailureModeVo;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmFailureMode;

import java.time.LocalDateTime;
import java.util.List;

import com.goodyear.xiot.alarm.srv.entity.AlarmFailureModeStatsVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 故障模式表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
public interface AlarmFailureModeMapper extends BaseMapper<AlarmFailureMode> {

    /**
     * 根据条件查询失效模式及设备信息
     *
     * @return 结果列表
     */
    @Select({
        "<script>",
        "SELECT afm.* ",
        "FROM alarm_failure_mode afm ",
        "<where>",
        "  afm.is_deleted != 1 ",
        "  <if test='vo.sensorType != null and vo.sensorType != \"\"'>",
        "    AND afm.Sensor_type = #{vo.sensorType} ",
        "  </if>",
        "  <if test='vo.failureModeName != null and vo.failureModeName != \"\"'>",
        "    AND LOWER(afm.failure_mode_name) LIKE CONCAT('%', LOWER(#{vo.failureModeName}), '%') ",
        "  </if>",
        "</where>",
        "</script>"
    })
    Page<AlarmFailureMode> pageByData(Page<AlarmFailureMode> page, @Param("vo")
    AlarmFailureModeVo failureModeVo);

    @Select({
        "<script>",
        "SELECT COUNT(al.alarm_log_id) \n" +
                "FROM alarm_log al \n" +
                "LEFT JOIN alarm_failure_mode afm ON al.failure_mode_id = afm.failure_mode_id\n" +
                "WHERE al.status = 4",
        "<if test='sensorType != null and sensorType != \"\"'>",
        "  AND afm.sensor_type = #{sensorType}",
        "</if>",
        "<if test=\"startTime != null \">",
        "    AND al.create_time &gt;= #{startTime}",
        "</if>",
        "<if test=\"endTime != null \">",
        "    AND al.create_time &lt;= #{endTime}",
        "</if>",
        "</script>"
    })
    int getTotalAlarmCount(@Param("sensorType") String sensorType, @Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime);

    @Select({
        "<script>",
        "SELECT",
        "  afm.failure_mode_id,",
        "  afm.failure_mode_name,",
        "  afm.sensor_type,",
        "  COUNT(al.alarm_log_id) AS failureCount,",
        "  MAX(afm.failure_mode_description) AS failure_mode_description,",
        "  MAX(afm.repair_method) AS repair_method,",
        "  0.0 AS failurePercent", // 先占位，后面Java端算
        "FROM alarm_failure_mode afm",
        "LEFT JOIN alarm_log al ON al.failure_mode_id = afm.failure_mode_id",
        "  AND al.status = 4",
        "<if test=\"startTime != null \">",
        "    AND al.create_time &gt;= #{startTime}",
        "</if>",
        "<if test=\"endTime != null \">",
        "    AND al.create_time &lt;= #{endTime}",
        "</if>",
        "<where>",
        "  <if test='sensorType != null and sensorType != \"\"'>",
        "    afm.sensor_type = #{sensorType}",
        "  </if>",
        "</where>",
        "GROUP BY afm.failure_mode_id, afm.failure_mode_name, afm.sensor_type",
        "</script>"
    })
    List<AlarmFailureModeStatsVo> getFailureModeStatsWithZeros(@Param("sensorType") String sensorType,@Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime);
}
