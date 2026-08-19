package com.goodyear.xiot.alarm.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmRtemCountVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 报警记录表 Mapper 接口
 * </p>
 */
public interface AlarmLogMapper extends BaseMapper<AlarmLog> {

    /**
     * 多表联合分页查询告警日志
     *
     * @param page     分页对象，MyBatis Plus会自动处理分页
     * @param queryVo  查询条件
     * @return 分页后的数据列表
     */
    @Select({
        "<script>",
        "SELECT",
        "  al.alarm_log_id,",
        "  al.alarm_con_id,",
        "  al.failure_mode_id,",
        "  al.status,",
        "  al.alarm_data,",
        "  al.create_time,",
        "  al.update_time,",
        "  al.recovery_time,",
        "  al.user_id,",
        "  al.user_name,",
        "  al.level,",
        "  ac.name AS alarmName,",
        "  ac.description,",
        "  ec.picture_url,",
        "  ec.area,",
        "  ec.equipment_name,",
        "  ec.equipment_part_name,",
        "  ec.sub_part_id,",
        "  ald.create_time alarTime,",
        "  ec.sub_part_name",
        "FROM alarm_log al",
        " left join alarm_log_details ald on ald.alarm_log_id = al.alarm_log_id and ald.process = '1' ",
        "LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id",
        "LEFT JOIN (",
        "  SELECT * FROM (",
        "    SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn",
        "    FROM equipment_configuration",
        "  ) tmp WHERE tmp.rn = 1",
        ") ec ON ec.sub_part_id = ac.sub_part_id",
        "<where>",
        "  <choose>",
        "    <when test=\"vo.status != null and vo.status != ''\">",
        "      al.status = #{vo.status}",
        "    </when>",
        "    <otherwise>",
        "      al.status != 4",
        "    </otherwise>",
        "  </choose>",
        "  <if test=\"vo.level != null and vo.level != ''\">",
        "    AND al.level = #{vo.level}",
        "  </if>",
        "  <if test=\"vo.area != null and vo.area != ''\">",
        "    AND ec.area = #{vo.area}",
        "  </if>",
        "  <if test=\"vo.equipmentName != null and vo.equipmentName != ''\">",
        "    AND ec.equipment_name = #{vo.equipmentName}",
        "  </if>",
        "  <if test=\"vo.equipmentPartName != null and vo.equipmentPartName != ''\">",
        "    AND ec.equipment_part_name = #{vo.equipmentPartName}",
        "  </if>",
        "  <if test=\"vo.subPartName != null and vo.subPartName != ''\">",
        "    AND ec.sub_part_name = #{vo.subPartName}",
        "  </if>",
        "  <if test=\"vo.userId != null\">",
        "    AND al.user_id = #{vo.userId}",
        "  </if>",
        "  <if test=\"vo.failureModeId != null\">",
        "    AND al.failure_mode_id = #{vo.failureModeId}",
        "  </if>",
        "  <if test=\"vo.startTime != null\">",
        "    AND ald.create_time &gt;= #{vo.startDateTime}",
        "  </if>",
        "  <if test=\"vo.endTime != null\">",
        "    AND ald.create_time &lt;= #{vo.endDateTime}",
        "  </if>",
        "<if test='vo.search != null and vo.search != \"\"'>" +
            "AND (" ,
            " al.alarm_log_id LIKE CONCAT('%', #{vo.search}, '%') or " ,
            " ac.name LIKE CONCAT('%', #{vo.search}, '%') or " ,
            " al.user_name LIKE CONCAT('%', #{vo.search}, '%') or " ,
            " ec.equipment_part_name LIKE CONCAT('%', #{vo.search}, '%') or " ,
            " ec.equipment_name LIKE CONCAT('%', #{vo.search}, '%') or " ,
            " ec.sub_part_name LIKE CONCAT('%', #{vo.search}, '%') " ,
            ")" ,
        "</if>" ,
        "</where>",
        "ORDER BY al.update_time DESC,al.alarm_log_id DESC",
        "</script>"
    })
    Page<AlarmLog> selectPageByConditions(Page<AlarmLog> page, @Param("vo") AlarmLogVo queryVo);

    @Select({
        "<script>",
        "SELECT COUNT(*)",
        "FROM alarm_log al",
        " left join alarm_log_details ald on ald.alarm_log_id = al.alarm_log_id and ald.process = '1' ",
        "LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id",
        "LEFT JOIN (",
        "  SELECT * FROM (",
        "    SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn",
        "    FROM equipment_configuration",
        "  ) tmp WHERE tmp.rn = 1",
        ") ec ON ec.sub_part_id = ac.sub_part_id",
        "<where>",
        "  <if test=\"vo.status != null and vo.status != ''\">",
        "    AND al.status = #{vo.status}",
        "  </if>",
        "  <if test=\"vo.level != null and vo.level != ''\">",
        "    AND al.level = #{vo.level}  AND al.status != 4 ",
        "  </if>",
        "  <if test=\"vo.area != null and vo.area != ''\">",
        "    AND ec.area = #{vo.area}",
        "  </if>",
        "  <if test=\"vo.equipmentName != null and vo.equipmentName != ''\">",
        "    AND ec.equipment_name = #{vo.equipmentName}",
        "  </if>",
        "  <if test=\"vo.equipmentPartName != null and vo.equipmentPartName != ''\">",
        "    AND ec.equipment_part_name = #{vo.equipmentPartName}",
        "  </if>",
        "  <if test=\"vo.subPartName != null and vo.subPartName != ''\">",
        "    AND ec.sub_part_name = #{vo.subPartName}",
        "  </if>",
        "</where>",
        "</script>"
    })
    int getGTYCount(@Param("vo") AlarmLogVo queryVo);

    @Select({
        "<script>",
        "SELECT",
        "  al.alarm_log_id,",
        "  al.alarm_con_id,",
        "  al.failure_mode_id,",
        "  al.status,",
        "  al.alarm_data,",
        "  al.create_time,",
        "  al.update_time,",
        "  al.recovery_time,",
        "  al.user_id,",
        "  al.user_name,",
        "  al.level,",
        "  ac.name AS alarmName,",
        "  ac.description,",
        "  ec.picture_url,",
        "  ec.area,",
        "  ec.equipment_name,",
        "  ec.equipment_part_name,",
        "  ec.sub_part_id,",
        "  ec.sub_part_name",
        "FROM alarm_log al",
        "LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id",
        "LEFT JOIN (",
        "  SELECT * FROM (",
        "    SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn",
        "    FROM equipment_configuration",
        "  ) tmp WHERE tmp.rn = 1",
        ") ec ON ec.sub_part_id = ac.sub_part_id",
        "<where>",
        "  <if test=\"alarmLogId != null\">",
        "    AND al.alarm_log_id = #{alarmLogId}",
        "  </if>",
        "</where>",
        "</script>"
    })
    AlarmLog getAlarmLog(Long alarmLogId);


    @Select({
            "<script>",
            "SELECT",
            "    ac.name AS alarmTypeName,",
            "    COUNT(al.alarm_log_id) AS num,",
            "    SUM(CASE WHEN al.level = '1' THEN 1 ELSE 0 END) AS generalNum,",
            "    SUM(CASE WHEN al.level = '2' THEN 1 ELSE 0 END) AS seriousNum",
            "FROM alarm_log al",
            "LEFT JOIN alarm_configuration ac ON al.alarm_con_id = ac.alarm_con_id",
            "WHERE al.alarm_con_id IN (",
            "    SELECT alarm_con_id",
            "    FROM alarm_configuration_details ad",
            "    WHERE ad.sensor_id IN (",
            "        SELECT sensor_id",
            "        FROM sensor_configuration",
            "        WHERE belong = 'rtem'",
            "    )",
            ")",
            "<if test=\"startTime != null and endTime != null\">",
            "    AND al.create_time BETWEEN #{startTime} AND #{endTime}",
            "</if>",
            "<if test=\"startTime != null and endTime == null\">",
            "    AND al.create_time &gt;= #{startTime}",
            "</if>",
            "<if test=\"startTime == null and endTime != null\">",
            "    AND al.create_time &lt;= #{endTime}",
            "</if>",
            "GROUP BY ac.name",
            "</script>"
    })
    List<XiotAlarmRtemCountVo> alarmRtemCount(@Param("startTime") String startTime, @Param("endTime") String endTime);

    @Select({
            "<script>",
            "SELECT",
            "    ac.alarm_con_id",
            "FROM alarm_configuration ac",
            "WHERE ac.type = #{code}",
            "</script>"
    })
    List<Long> selectConfigIdByConfigType(String code);
}
