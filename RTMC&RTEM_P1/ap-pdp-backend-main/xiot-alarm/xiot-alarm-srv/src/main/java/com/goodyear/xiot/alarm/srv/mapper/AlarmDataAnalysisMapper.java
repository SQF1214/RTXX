package com.goodyear.xiot.alarm.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.srv.entity.*;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 报警数据分析 Mapper 接口
 * </p>
 *
 */
public interface AlarmDataAnalysisMapper extends BaseMapper<AlarmLog> {

    /**
     * 开机时间
     */
    @Select({
        "<script>",
        "select sum(seconds) seconds from extruder_data where Line_in_prod='1'" ,
            "<if test='startTime != null '>",
            "    AND start_time &gt;= #{startTime,jdbcType=TIMESTAMP} ",
            "</if>",
            "<if test='endTime != null '>",
            "    AND end_time &lt;= #{endTime,jdbcType=TIMESTAMP} ",
            "</if>",
        "</script>"
    })
    Long getPowerOnSeconds(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
    /**
     * 小停机时间
     */
    @Select({
            "<script>",
            "select count(1) total from extruder_data where Line_in_prod='2' " ,
            "<if test='startTime != null '>",
            "    AND start_time &gt;= #{startTime} ",
            "</if>",
            "<if test='endTime != null '> ",
            "    AND end_time &lt;= #{endTime} ",
            "</if>",
            "</script>"
    })
    Long getLowDownCount(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
    /**
     * 按天统计运行时间比例
     */
    @Select({
            "<script>",
            "WITH RECURSIVE date_series AS ( " ,
                    "    SELECT date(#{startTime}) AS date " ,
                    "    UNION ALL " ,
                    "    SELECT DATE_ADD(date, INTERVAL 1 DAY) " ,
                    "    FROM date_series " ,
                    "    WHERE date &lt; date(#{endTime}) " ,
                    ")" ,
                    "SELECT ",
                    "    ds.date AS day, ",
                    "    IFNULL(SUM(t.seconds), 0)/(24*60*60)*100 AS value" ,
                    "FROM date_series ds " ,
                    " left join (select * from   extruder_data  where Line_in_prod = '1') t ON DATE(t.start_time) = ds.date " ,
                    "GROUP BY ds.date " ,
                    "ORDER BY ds.date; ",
            "</script>"
    })
    List<Map<String,Double>> countRunTimeByDay(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
    /**
     * 按周统计运行时间
     */
    @Select({
            "<script>",
            "SELECT " ,
                    "    CONCAT(YEAR(start_time), '-', LPAD(WEEK(start_time, 3), 2, '0')) AS week,  " ,
                    "    SUM(seconds)/((COUNT(DISTINCT DATE(start_time)))*24*60*60)*100 AS value " ,
                    " FROM extruder_data " ,
                    " where Line_in_prod='1' " ,
                    " and start_time BETWEEN #{startTime} AND #{endTime} " ,
                    " GROUP BY week ",
            "</script>"
    })
    List<Map<String,Object>>  countRunTimeByWeek(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
    /**
     * 按月统计运行时间
     */
    @Select({
            "<script>",
            "SELECT " ,
                    "DATE_FORMAT(start_time, '%Y-%m') AS month," ,
                    "    SUM(seconds)/((COUNT(DISTINCT DATE(start_time)))*24*60*60)*100 AS value " ,
                    "FROM extruder_data " ,
                    "where Line_in_prod='1' and start_time BETWEEN #{startTime} AND #{endTime} " ,
                    "GROUP BY month " ,
                    "ORDER BY month ",
            "</script>"
    })
    List<Map<String,Object>>  countRunTimeByMonth(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
    /**
     * 按天统计小停机次数
     */
    @Select({
            "<script>",
            "WITH RECURSIVE date_series AS ( " ,
            "    SELECT date(#{startTime}) AS date " ,
            "    UNION ALL " ,
            "    SELECT DATE_ADD(date, INTERVAL 1 DAY) " ,
            "    FROM date_series " ,
            "    WHERE date &lt; date(#{endTime}) " ,
            ") " ,
            "SELECT ",
            "ds.date AS day,count(t.id) value " ,
            "FROM date_series ds  " ,
            " left join (select * from   extruder_data  where Line_in_prod = '2') t ON DATE(t.start_time) = ds.date " ,
            "GROUP BY ds.date ORDER BY ds.date ",
            "</script>"
    })
    List<Map<String,Object>> countSmallDownNumByDay(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
    /**
     * 按周统计小停机次数
     */
    @Select({
            "<script>",
            "SELECT " ,
                    "    CONCAT(YEAR(start_time), '-', LPAD(WEEK(start_time, 3), 2, '0')) AS week, " ,
                    "    count(id) AS value " ,
                    " FROM extruder_data " ,
                    " where Line_in_prod='2' " ,
                    " and start_time BETWEEN #{startTime} AND #{endTime} " ,
                    " GROUP BY week ",
            "</script>"
    })
    List<Map<String,Object>>  countSmallDownNumByWeek(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
    /**
     * 按月统计小停机次数
     */
    @Select({
            "<script>",
            "SELECT " ,
                    "    DATE_FORMAT(start_time, '%Y-%m') AS month, " ,
                    "    count(id) AS value " ,
                    "FROM extruder_data " ,
                    "where Line_in_prod='2' and start_time BETWEEN #{startTime} AND #{endTime} " ,
                    "GROUP BY month " ,
                    "ORDER BY month;",
            "</script>"
    })
    List<Map<String,Object>>  countSmallDownNumByMonth(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
    /**
     * 查询所有部件rtmc
     */
    @Select({
            "<script>",
            "select equipment_part_name from equipment_configuration where area='EXT' and equipment_name='EXTRU03' GROUP BY equipment_part_name",
            "</script>"
    })
    List<String>  getEquipmentNams();

    /**
     * 查询所有部件rtem
     */
    @Select({
            "<script>",
            "select equipment_part_name from equipment_configuration " +
                    "where area!='EXT' and equipment_name!='EXTRU03' GROUP BY equipment_part_name",
            "</script>"
    })
    List<String>  getRtemEquipmentNams();

    /**
     * 统计部件报警数量
     */
    @Select({
            "<script>",
            "SELECT",
            "  ec.equipment_part_name equipmentPartName,count(al.alarm_log_id) total ",
            "FROM alarm_log al",
            " left join alarm_log_details ald on ald.alarm_log_id = al.alarm_log_id and ald.process = '1' ",
            "LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id",
            "LEFT JOIN (",
            "  SELECT * FROM (",
            "    SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn",
            "    FROM equipment_configuration",
            "  ) tmp WHERE tmp.rn = 1",
            ") ec ON ec.sub_part_id = ac.sub_part_id ",
            "<where>",
            "<if test=\"epNameList != null and epNameList.size()>0\">",
            " ec.equipment_part_name in  ",
            "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
            "#{name}",
            "</foreach>",
            "</if>",
            "  <if test=\"startTime != null\">",
            "    AND ald.create_time &gt;= #{startTime}",
            "  </if>",
            "  <if test=\"endTime != null\">",
            "    AND ald.create_time &lt;= #{endTime}",
            "  </if>",
            "</where>",
            "group by ec.equipment_part_name",
            "</script>"
    })
    List<Map<String,Object>> getAlarmByEquipment(@Param("epNameList") List<String> epNameList, @Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime);

    /**
     * 通过故障模式统计报警信息
     */
    @Select({
            "<script>",
            " SELECT " ,
            " afm.failure_mode_name modeName," ,
            " COUNT(al.alarm_log_id) AS alarmTotal" ,
            " FROM alarm_failure_mode afm" ,
            " LEFT JOIN alarm_log al ON al.failure_mode_id = afm.failure_mode_id" ,
            " left join alarm_log_details ald on ald.alarm_log_id = al.alarm_log_id and ald.process = '1' ",
            " LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id" ,
            " LEFT JOIN (" ,
            "   SELECT * FROM (" ,
            "     SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn" ,
            "     FROM equipment_configuration" ,
            "   ) tmp WHERE tmp.rn = 1" ,
            " ) ec ON ec.sub_part_id = ac.sub_part_id" ,
            "<where>",
            "<if test=\"epNameList != null and epNameList.size()>0\">",
            " ec.equipment_part_name in  ",
                "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
                    "#{name}",
                "</foreach>",
            "</if>",
            "  <if test=\"startTime != null\">",
            "    AND ald.create_time &gt;= #{startTime}",
            "  </if>",
            "  <if test=\"endTime != null\">",
            "    AND ald.create_time &lt;= #{endTime}",
            "  </if>",
            "</where>",
            " GROUP BY afm.failure_mode_name" ,
            " order by alarmTotal desc ",
            "</script>"
    })
    List<Map<String,Object>> getAlarmByEname(@Param("epNameList") List<String> epNameList, @Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime);

    /**
     * 统计报警数量
     * @param epNameList 部件名称
     * @param subPartNameList 子部件名称
     * @param level 报警等级
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    @Select({
            "<script>",
            " SELECT count(*)  FROM alarm_log al ",
            " left join alarm_log_details ald on ald.alarm_log_id = al.alarm_log_id and ald.process = '1' ",
            " LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id ",
            " LEFT JOIN ( ",
            "  SELECT * FROM (",
            "    SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn",
            "    FROM equipment_configuration",
            "  ) tmp WHERE tmp.rn = 1",
            " ) ec ON ec.sub_part_id = ac.sub_part_id ",
            "<where>",
            "<if test=\"epNameList != null and epNameList.size()>0\">",
            "  ec.equipment_part_name in  ",
            "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
            "#{name}",
            "</foreach>",
            "</if>",
            "  <if test=\"startTime != null\">",
            "    AND ald.create_time &gt;= #{startTime}",
            "  </if>",
            "  <if test=\"endTime != null\">",
            "    AND ald.create_time &lt;= #{endTime}",
            "  </if>",
            "  <if test=\"level != null and level != ''\">",
            "    AND al.level = #{level}   ",
            "  </if>",
            "<if test=\"subPartNameList != null and subPartNameList.size()>0\">",
            "    AND ec.sub_part_name in ",
            "<foreach collection='subPartNameList' item='spname' open='(' separator=',' close=')'>",
            "#{spname}",
            "</foreach>",
            "</if>",
            "</where>",
            "</script>"
    })
    int getAlarmCount(@Param("epNameList") List<String> epNameList,
                                           @Param("subPartNameList") List<String> subPartNameList,
                                           @Param("level") String level,
                                           @Param("startTime") LocalDate startTime,
                                           @Param("endTime") LocalDate endTime);
    /**
     * 按月统计报警数量
     * @param epNameList 部件名称
     * @param subPartNameList 子部件名称
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    @Select({
            "<script>",
            " SELECT DATE_FORMAT(al.create_time, '%Y-%m') AS month,count(*) total FROM alarm_log al ",
            " left join alarm_log_details ald on ald.alarm_log_id = al.alarm_log_id and ald.process = '1' ",
            " LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id ",
            " LEFT JOIN ( ",
            "  SELECT * FROM (",
            "    SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn",
            "    FROM equipment_configuration",
            "  ) tmp WHERE tmp.rn = 1",
            " ) ec ON ec.sub_part_id = ac.sub_part_id ",
            "<where> 1=1",
            "<if test=\"epNameList != null and epNameList.size()>0\">",
            " and ec.equipment_part_name in  ",
            "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
            "#{name}",
            "</foreach>",
            "</if>",
            "  <if test=\"startTime != null\">",
            "    AND ald.create_time &gt;= #{startTime}",
            "  </if>",
            "  <if test=\"endTime != null\">",
            "    AND ald.create_time &lt;= #{endTime}",
            "  </if>",
            "<if test=\"subPartNameList != null and subPartNameList.size()>0\">",
            "    AND ec.sub_part_name in ",
            "<foreach collection='subPartNameList' item='spname' open='(' separator=',' close=')'>",
            "#{spname}",
            "</foreach>",
            "</if>",
            "  <if test=\"level != null\">",
            "    AND al.level = #{level}",
            "  </if>",
            "</where>",
            "GROUP BY month ORDER BY month",
            "</script>"
    })
    List<Map<String,Object>> getAlarmCountByMonth(@Param("epNameList") List<String> epNameList,
                                                  @Param("subPartNameList") List<String> subPartNameList,
                                                  @Param("level") String level,
                                                  @Param("startTime") LocalDate startTime,
                                                  @Param("endTime") LocalDate endTime);

    /**
     * 按周统计报警数量
     * @param epNameList 部件名称
     * @param subPartNameList 子部件名称
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    @Select({
            "<script>",
            " SELECT CONCAT(YEAR(al.create_time), '-', LPAD(WEEK(al.create_time, 3), 2, '0')) AS week,count(*) total FROM alarm_log al ",
            " left join alarm_log_details ald on ald.alarm_log_id = al.alarm_log_id and ald.process = '1' ",
            " LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id ",
            " LEFT JOIN ( ",
            "  SELECT * FROM (",
            "    SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn",
            "    FROM equipment_configuration",
            "  ) tmp WHERE tmp.rn = 1",
            " ) ec ON ec.sub_part_id = ac.sub_part_id ",
            "<where> 1=1",
            "<if test=\"epNameList != null and epNameList.size()>0\">",
            " and ec.equipment_part_name in  ",
            "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
            "#{name}",
            "</foreach>",
            "</if>",
            "  <if test=\"startTime != null\">",
            "    AND ald.create_time &gt;= #{startTime}",
            "  </if>",
            "  <if test=\"endTime != null\">",
            "    AND ald.create_time &lt;= #{endTime}",
            "  </if>",
            "<if test=\"subPartNameList != null and subPartNameList.size()>0\">",
            "    AND ec.sub_part_name in ",
            "<foreach collection='subPartNameList' item='spname' open='(' separator=',' close=')'>",
            "#{spname}",
            "</foreach>",
            "</if>",
            "  <if test=\"level != null\">",
            "    AND al.level = #{level}",
            "  </if>",
            "</where>",
            "GROUP BY week ORDER BY week",
            "</script>"
    })
    List<Map<String,Object>> getAlarmCountByWeek(@Param("epNameList") List<String> epNameList,
                                                  @Param("subPartNameList") List<String> subPartNameList,
                                                 @Param("level") String level,
                                                  @Param("startTime") LocalDate startTime,
                                                  @Param("endTime") LocalDate endTime);
    /**
     * 按天统计报警数量
     * @param epNameList 部件名称
     * @param subPartNameList 子部件名称
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    @Select({
            "<script>",
                "WITH RECURSIVE date_series AS (\n" ,
                 "    SELECT CAST(#{startTime} AS DATE) AS stat_date \n" ,
                 "    UNION ALL\n" ,
                 "    SELECT DATE_ADD(stat_date, INTERVAL 1 DAY)\n" ,
                 "    FROM date_series\n" ,
                 "    WHERE stat_date &lt; #{endTime}\n" ,
                 ")\n" ,
                 "SELECT \n" ,
                 "    ds.stat_date AS day,\n" ,
                 "    IFNULL(COUNT(DISTINCT al.alarm_log_id), 0) AS total\n" ,
                 " FROM date_series ds\n" ,
                 " left join (\n" +
                         "select ald.create_time,al.alarm_log_id\n" +
                         "from alarm_log al\n" ,
                 " left join alarm_log_details ald on ald.alarm_log_id = al.alarm_log_id and ald.process = '1' ",
                 " LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id\n" ,
                 " LEFT JOIN (\n" ,
                 "    SELECT * FROM (\n" ,
                 "        SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn\n" ,
                 "        FROM equipment_configuration\n" ,
                 "    ) tmp WHERE tmp.rn = 1\n" ,
                 ") ec ON ec.sub_part_id = ac.sub_part_id  " ,
            "<where> 1=1",
            "<if test=\"epNameList != null and epNameList.size()>0\">",
            " and ec.equipment_part_name in  ",
            "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
            "#{name}",
            "</foreach>",
            "</if>",
            "<if test=\"subPartNameList != null and subPartNameList.size()>0\">",
            "    AND ec.sub_part_name in ",
            "<foreach collection='subPartNameList' item='spname' open='(' separator=',' close=')'>",
            "#{spname}",
            "</foreach>",
            "</if>",
            "  <if test=\"level != null\">",
            "    AND al.level = #{level}",
            "  </if>",
            "</where>",
            ") al ON ds.stat_date = DATE(al.create_time) ",
            "GROUP BY ds.stat_date ORDER BY ds.stat_date",
            "</script>"
    })
    List<Map<String,Object>> getAlarmCountByday(@Param("epNameList") List<String> epNameList,
                                                 @Param("subPartNameList") List<String> subPartNameList,
                                                @Param("level") String level,
                                                 @Param("startTime") LocalDate startTime,
                                                 @Param("endTime") LocalDate endTime);

    /**
     * 报警处置数据统计
     * @param epNameList 部件名称
     * @param subPartNameList 子部件名称
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    @Select({
            "<script>",
            "SELECT (sum(al.c2)/60)/sum(c2_count) confirm,\n" +
                    "(sum(al.c3)/60)/sum(c3_count) disposal,\n" +
                    "(sum(al.c4)/60)/sum(c4_count) recover,\n" +
                    "(sum(al.c5)/60)/sum(c5_count) alarmClose\n" +
                    "FROM (\n" +
                    "select alarm_log_id,create_time,alarm_con_id,sum(c2) c2,sum(c3) c3,sum(c4) c4,sum(c5) c5 ,\n" +
                    "case when sum(c2)>0 then 1 else 0 end as c2_count,\n" +
                    "case when sum(c3)>0 then 1 else 0 end as c3_count,\n" +
                    "case when sum(c4)>0 then 1 else 0 end as c4_count,\n" +
                    "case when sum(c5)>0 then 1 else 0 end as c5_count\n" +
                    "from (\n" +
                    "select alarm_log_id,create_time,alarm_con_id,\n" +
                    "case when max(ald2) is null then 0 \n" +
                    "     when max(ald1) is not null then TIMESTAMPDIFF(SECOND, max(ald1), max(ald2))\n" +
                    "\t\t else 0 end c2,\n" +
                    "case when max(ald3) is null then 0 \n" +
                    "     when max(ald2) is not null then TIMESTAMPDIFF(SECOND, max(ald2), max(ald3))\n" +
                    "     when max(ald1) is not null then TIMESTAMPDIFF(SECOND, max(ald1), max(ald3))\n" +
                    "     else 0 end c3,\n" +
                    "case when max(ald4) is null then 0 \n" +
                    "     when max(ald3) is not null then TIMESTAMPDIFF(SECOND, max(ald3), max(ald4))\n" +
                    "     when max(ald2) is not null then TIMESTAMPDIFF(SECOND, max(ald2), max(ald4))\n" +
                    "     when max(ald1) is not null then TIMESTAMPDIFF(SECOND, max(ald1), max(ald4))\n" +
                    "     else 0 end c4,\n" +
                    "case when max(ald5) is null then 0 \n" +
                    "     when max(ald4) is not null then TIMESTAMPDIFF(SECOND, max(ald4), max(ald5))\n" +
                    "     when max(ald3) is not null then TIMESTAMPDIFF(SECOND, max(ald3), max(ald5))\n" +
                    "     when max(ald2) is not null then TIMESTAMPDIFF(SECOND, max(ald2), max(ald5))\n" +
                    "     when max(ald1) is not null then TIMESTAMPDIFF(SECOND, max(ald1), max(ald5))\n" +
                    "     else 0 end c5\n" +
                    "from (\n" +
                    "select al.alarm_log_id,ald.create_time,al.alarm_con_id,\n" +
                    "case when ald.process = '1' then ald.create_time  else null end as ald1,\n" +
                    "case when ald.process = '2' then ald.create_time  else null end as ald2,\n" +
                    "case when ald.process = '3' then ald.create_time  else null end as ald3,\n" +
                    "case when ald.process = '4' then ald.create_time  else null end as ald4,\n" +
                    "case when ald.process = '5' then ald.create_time  else null end as ald5\n" +
                    "from alarm_log al\n" +
                    "left join alarm_log_details ald on al.alarm_log_id = ald.alarm_log_id\n" +
                    ") x group by alarm_log_id\n" +
                    "HAVING max(ald5) is not null\n" +
                    ") t group by  alarm_log_id,create_time,alarm_con_id\n" +
                    ") al\n" +
                    "        LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id\n" +
                    "        LEFT JOIN (\n" +
                    "          SELECT * FROM (\n" +
                    "            SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn\n" +
                    "            FROM equipment_configuration\n" +
                    "          ) tmp WHERE tmp.rn = 1\n" +
                    "        ) ec ON ec.sub_part_id = ac.sub_part_id",
            "<where>",
            "<if test=\"epNameList != null and epNameList.size()>0\">",
            "  ec.equipment_part_name in  ",
            "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
            "#{name}",
            "</foreach>",
            "</if>",
            "  <if test=\"startTime != null\">",
            "    AND al.create_time &gt;= #{startTime}",
            "  </if>",
            "  <if test=\"endTime != null\">",
            "    AND al.create_time &lt;= #{endTime}",
            "  </if>",
            "<if test=\"subPartNameList != null and subPartNameList.size()>0\">",
            "    AND ec.sub_part_name in ",
            "<foreach collection='subPartNameList' item='spname' open='(' separator=',' close=')'>",
            "#{spname}",
            "</foreach>",
            "</if>",
            "</where>",
            "</script>"
    })
    Map<String,Object> getAlarmHandCount(@Param("epNameList") List<String> epNameList,
                                                @Param("subPartNameList") List<String> subPartNameList,
                                                @Param("startTime") LocalDate startTime,
                                                @Param("endTime") LocalDate endTime);

    /**
     * 处置时间排名前五的报警记录
     * @param epNameList 部件名称
     * @param subPartNameList 子部件名称
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    @Select({
            "<script>",
            "SELECT alarm_log_id,al.create_time,c_total,afm.failure_mode_name,ac.name,c2,c4,c5\n" +
                    "FROM (\n" +
                    "select alarm_log_id,create_time,alarm_con_id,sum(c2) c2,sum(c4) c4,sum(c5) c5 ,sum(c2)+sum(c4)+sum(c5) c_total,failure_mode_id\n" +
                    "from (\n" +
                    "select alarm_log_id,create_time,alarm_con_id,failure_mode_id,\n" +
                    "case when max(ald2) is null then 0 \n" +
                    "     when max(ald1) is not null then TIMESTAMPDIFF(SECOND, max(ald1), max(ald2))\n" +
                    "\t\t else 0 end c2,\n" +
                    "case when max(ald3) is null then 0 \n" +
                    "     when max(ald2) is not null then TIMESTAMPDIFF(SECOND, max(ald2), max(ald3))\n" +
                    "     when max(ald1) is not null then TIMESTAMPDIFF(SECOND, max(ald1), max(ald3))\n" +
                    "     else 0 end c3,\n" +
                    "case when max(ald4) is null then 0 \n" +
                    "     when max(ald3) is not null then TIMESTAMPDIFF(SECOND, max(ald3), max(ald4))\n" +
                    "     when max(ald2) is not null then TIMESTAMPDIFF(SECOND, max(ald2), max(ald4))\n" +
                    "     when max(ald1) is not null then TIMESTAMPDIFF(SECOND, max(ald1), max(ald4))\n" +
                    "     else 0 end c4,\n" +
                    "case when max(ald5) is null then 0 \n" +
                    "     when max(ald4) is not null then TIMESTAMPDIFF(SECOND, max(ald4), max(ald5))\n" +
                    "     when max(ald3) is not null then TIMESTAMPDIFF(SECOND, max(ald3), max(ald5))\n" +
                    "     when max(ald2) is not null then TIMESTAMPDIFF(SECOND, max(ald2), max(ald5))\n" +
                    "     when max(ald1) is not null then TIMESTAMPDIFF(SECOND, max(ald1), max(ald5))\n" +
                    "     else 0 end c5\n" +
                    "from (\n" +
                    "select al.alarm_log_id,al.create_time,al.alarm_con_id,al.failure_mode_id,\n" +
                    "case when ald.process = '1' then ald.create_time  else null end as ald1,\n" +
                    "case when ald.process = '2' then ald.create_time  else null end as ald2,\n" +
                    "case when ald.process = '3' then ald.create_time  else null end as ald3,\n" +
                    "case when ald.process = '4' then ald.create_time  else null end as ald4,\n" +
                    "case when ald.process = '5' then ald.create_time  else null end as ald5\n" +
                    "from alarm_log al\n" +
                    "left join alarm_log_details ald on al.alarm_log_id = ald.alarm_log_id\n" +
                    ") x group by alarm_log_id,create_time,alarm_con_id,failure_mode_id\n" +
                    "HAVING max(ald5) is not null\n" +
                    ") t  group by  alarm_log_id,create_time,alarm_con_id\n" +
                    ") al\n" +
                    "left join alarm_failure_mode afm on afm.failure_mode_id = al.failure_mode_id\n" +
                    "        LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id\n" +
                    "        LEFT JOIN (\n" +
                    "          SELECT * FROM (\n" +
                    "            SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn\n" +
                    "            FROM equipment_configuration\n" +
                    "          ) tmp WHERE tmp.rn = 1\n" +
                    "        ) ec ON ec.sub_part_id = ac.sub_part_id",
            "<where>",
            "<if test=\"epNameList != null and epNameList.size()>0\">",
            "  ec.equipment_part_name in  ",
            "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
            "#{name}",
            "</foreach>",
            "</if>",
            "  <if test=\"startTime != null\">",
            "    AND al.create_time &gt;= #{startTime}",
            "  </if>",
            "  <if test=\"endTime != null\">",
            "    AND al.create_time &lt;= #{endTime}",
            "  </if>",
            "<if test=\"subPartNameList != null and subPartNameList.size()>0\">",
            "    AND ec.sub_part_name in ",
            "<foreach collection='subPartNameList' item='spname' open='(' separator=',' close=')'>",
            "#{spname}",
            "</foreach>",
            "</if>",
            "</where>",
            " order by al.c_total desc limit 5",
            "</script>"
    })
    List<AlarmHandTopVo> getAlarmHandTop(@Param("epNameList") List<String> epNameList,
                                         @Param("subPartNameList") List<String> subPartNameList,
                                         @Param("startTime") LocalDate startTime,
                                         @Param("endTime") LocalDate endTime);

    /**
     * 条件查询小停机数据，用于导出
     */
    @Select({
            "<script>",
            "select * from extruder_data where Line_in_prod='2' " ,
            "  <if test=\"startTime != null\">",
            "    AND start_time &gt;= #{startTime}",
            "  </if>",
            "  <if test=\"endTime != null\">",
            "    AND end_time &lt;= #{endTime}",
            "  </if>",
            "order by start_time",
            "</script>"
    })
    List<ExtruderData> getExtruderDataForExport(
                                             @Param("startTime") LocalDateTime startTime,
                                             @Param("endTime") LocalDateTime endTime);


    /**
     * MTTR 查询报警相关数据
     */
    @Select({
            "<script>",
            "select al.alarm_log_id,al.alarm_con_id,al.failure_mode_id,\n" +
                    "ald.c1 create_time,ald.c4 recovery_time,TIMESTAMPDIFF(SECOND, ald.c1, ald.c4) recovery_second\n" +
                    "from alarm_log al\n" +
                    "left join (\n" +
                    "select alarm_log_id,max(c1) c1,max(c4) c4 from (\n" +
                    "select alarm_log_id, \n" +
                    "case when process='1' then create_time else null end as c1,\n" +
                    "case when process='4' then create_time else null end as c4\n" +
                    "from alarm_log_details   \n" +
                    ") t \n" +
                    "group by alarm_log_id\n" +
                    "having max(c4) is not null and max(c1) is not null\n" +
                    ") ald on al.alarm_log_id = ald.alarm_log_id\n" +
                    "LEFT JOIN alarm_configuration ac ON ac.alarm_con_id = al.alarm_con_id\n" +
                    "        LEFT JOIN (\n" +
                    "          SELECT * FROM (\n" +
                    "            SELECT *, ROW_NUMBER() OVER (PARTITION BY sub_part_id ORDER BY id) AS rn\n" +
                    "            FROM equipment_configuration\n" +
                    "          ) tmp WHERE tmp.rn = 1\n" +
                    "        ) ec ON ec.sub_part_id = ac.sub_part_id\n" +
                    "where TIMESTAMPDIFF(SECOND, ald.c1, ald.c4)>0 and ald.c4 is not null and ald.c1 is not null " +
                    "and al.create_time &gt;= #{startTime}  and al.create_time &lt;= #{endTime}\n" +
                    "<if test=\"epNameList != null and epNameList.size()>0\">",
                        " and  ec.equipment_part_name in  ",
                        "<foreach collection='epNameList' item='name' open='(' separator=',' close=')'>",
                            "#{name}",
                        "</foreach>",
                    "</if>",
                    "order by al.create_time",
            "</script>"
    })
    List<AlarmLog> getAlarmLogByTime(@Param("startTime") LocalDateTime startTime,
                                     @Param("endTime") LocalDateTime endTime,@Param("epNameList") List<String> epNameList);
}