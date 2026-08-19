package com.goodyear.xiot.alarm.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import java.util.Map;

import com.goodyear.xiot.alarm.srv.entity.AlarmLogDetails;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 报警记录详情表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2025-07-24
 */
public interface AlarmLogDetailsMapper extends BaseMapper<AlarmLogDetails> {

    /**
     * 根据告警日志ID查询详情，并计算处理时长
     *
     * @param alarmLogId 告警日志ID
     * @return 告警详情列表，包含处理时长
     */
    @Select({
        "<script>",
        "SELECT ",
        "  ald.id, ",
        "  ald.alarm_log_id, ",
        "  afm.failure_mode_id, ",
        "  afm.failure_mode_name, ",
        "  ald.process, ",
        "  ald.operate, ",
        "  ald.user_id, ",
        "  ald.user_name, ",
        "  ald.description, ",
        "  ald.picture_url, ",
        "  ald.create_time, ",
        "  ald.update_time, ",
        "  al.alarm_con_id",
        "FROM ",
        "  alarm_log_details ald ",
        "LEFT JOIN alarm_log al ON al.alarm_log_id = ald.alarm_log_id ",
        "LEFT JOIN alarm_failure_mode afm ON al.failure_mode_id = afm.failure_mode_id ",
        "<where>",
        "    <if test='alarmLogId != null'>",
        "        AND ald.alarm_log_id = #{alarmLogId}",
        "    </if>",
        "</where>",
        "ORDER BY ald.process",
        "</script>"
    })
    List<AlarmLogDetails> selectListById(Long alarmLogId);

    /**
     * 根据告警日志ID查询传感器id
     *
     * @param alarmLogId 告警日志ID
     * @return 传感器id，重复的只取一条
     */
    @Select({
            "<script>",
            "select sc.sensor_type,al.level from alarm_log al " +
                    "join alarm_configuration ac on al.alarm_con_id = ac.alarm_con_id " +
                    "join alarm_configuration_details acd on acd.alarm_con_id = ac.alarm_con_id " +
                    "join sensor_configuration sc on sc.sensor_id = acd.sensor_id " +
                    "where al.alarm_log_id=#{alarmLogId} limit 1",
            "</script>"
    })
    Map<String,String> getSensorTypeByLogId(Long alarmLogId);
}
