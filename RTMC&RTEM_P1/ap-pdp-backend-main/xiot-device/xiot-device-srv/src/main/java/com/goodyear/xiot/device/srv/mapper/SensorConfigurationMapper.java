package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.SensorConfigurationDto;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 传感器配置信息表 Mapper 接口
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
public interface SensorConfigurationMapper extends BaseMapper<SensorConfiguration> {
  @Select("<script>" +
          "select s.id,s.belong,s.sensor_id,s.sensor_name,s.sensor_type,s.sap_functional_location,s.sub_part_id,s.position,s.picture_url," +
          "e.sub_part_name from sensor_configuration s left join equipment_configuration e " +
          "on s.sub_part_id = e.sub_part_id where 1=1 "+
          "<if test='search != null and search != \"\"'>" +
          "AND (" +
          " s.sensor_id LIKE CONCAT('%', #{search}, '%') or " +
          " s.sensor_name LIKE CONCAT('%', #{search}, '%') or " +
          " s.sensor_type LIKE CONCAT('%', #{search}, '%') or " +
          " s.sap_functional_location LIKE CONCAT('%', #{search}, '%') or " +
          " s.sub_part_id LIKE CONCAT('%', #{search}, '%') or " +
          " e.sub_part_name LIKE CONCAT('%', #{search}, '%')" +
          ")" +
          "</if>" +
          "</script>"
  )
  Page<SensorConfiguration> getAllSensorConfigurations(Page<SensorConfiguration> page, @Param("search") String search);

  /**
   * 查询已存在的传感器类型
   * @return
   */
  @Select("<script>" +
          "select sensor_type from sensor_configuration group by sensor_type " +
          "</script>"
  )
  List<String> getSensorType();
  /**
   * 根据类型查询传感器及其状态
   * @return
   */
  @Select("<script>" +
          "select * from ( " +
          "select ROW_NUMBER() over(PARTITION by sc.sensor_id order by al.level desc ) rn, sc.sensor_id sensorId,sc.sensor_name sensorName,sc.sensor_type sensorType,sc.sap_functional_location sapFunctionalLocation,sc.sub_part_id subPartId,sc.position, \n" +
          "al.alarm_log_id alarmLogId,al.`level`,al.`status`,al.alarm_data alarmData,al.user_id userId,al.create_time createTime,al.recovery_time recoveryTime,\n" +
          "ec.sub_part_name subPartName,ac.name " +
          "from sensor_configuration sc \n" +
          "left join alarm_configuration_details acd on sc.sensor_id = acd.sensor_id \n" +
          "left join alarm_configuration ac on acd.alarm_con_id = ac.alarm_con_id \n" +
          "left join alarm_log al on al.alarm_con_id = ac.alarm_con_id  and al.status &lt; 3 \n" +
          "left join equipment_configuration ec on sc.sub_part_id = ec.sub_part_id\n" +
          "where sc.sensor_type = #{sensorType} " +
          ") t where rn=1" +
          "</script>"
  )
  List<SensorConfigurationDto> getSensorByType(@Param("sensorType") String sensorType);

  /**
   * 按天、周、月的维度统计传感器报警信息
   * @return
   */
  @Select("<script>" +
          "select sensor_type sensorType,sum(e1) general,sum(e2) serious from ( " +
          "select al.`alarm_log_id`,sc.sensor_type,CASE when al.level=1 then 1 else 0 end as e1,CASE when al.level=2 then 1 else 0 end as e2 " +
          "from alarm_log al " +
          "left join alarm_configuration ac on al.alarm_con_id = ac.alarm_con_id " +
          "left join alarm_configuration_details acd on acd.alarm_con_id = ac.alarm_con_id " +
          "left join sensor_configuration sc on sc.sensor_id = acd.sensor_id " +
          "where sc.sensor_type is not null and sc.sensor_type!='' " +
          "<if test='cycle != null and cycle != \"\" and cycle == \"month\"'> " +
          "and al.create_time &gt;= DATE_FORMAT(NOW(), '%Y-%m-01') AND LAST_DAY(NOW()) " +
          "</if> " +
          "<if test='cycle != null and cycle != \"\" and cycle == \"week\"'> " +
          "and al.create_time &gt;= STR_TO_DATE(CONCAT(YEARWEEK(NOW(), 1), ' Monday'), '%x%v %W')" +
          "</if> " +
          "<if test='cycle != null and cycle != \"\" and cycle == \"day\"'> " +
          "and al.create_time &gt;= DATE(NOW()) " +
          "</if> " +
          "group by al.alarm_log_id,sc.sensor_type,al.level " +
          ") t group by sensor_type " +
          "</script>"
  )
  List<Map<String, Object>> countSensorByType(@Param("cycle") String cycle);
  /**
   * 当前、周、月的维度统计传感器报警信息
   * @return
   */
  @Select("<script>" +
          "select sensor_type sensorType,sum(e1) general,sum(e2) serious from ( " +
          "select al.`alarm_log_id`,sc.sensor_type,CASE when al.level=1 then 1 else 0 end as e1,CASE when al.level=2 then 1 else 0 end as e2 " +
          "from alarm_log al " +
          "left join alarm_configuration ac on al.alarm_con_id = ac.alarm_con_id " +
          "left join alarm_configuration_details acd on acd.alarm_con_id = ac.alarm_con_id " +
          "left join sensor_configuration sc on sc.sensor_id = acd.sensor_id " +
          "where sc.sensor_type is not null and sc.sensor_type!='' and sc.sensor_type =#{sensorType}" +
          "<if test='cycle != null and cycle != \"\" and cycle == \"nowAlarm\"'> " +
          "and al.status &lt; 3  " +
          "</if> " +
          "<if test='startDate != null '> " +
          "and DATE(al.create_time) &gt;= #{startDate} " +
          "</if> " +
          "group by al.alarm_log_id,sc.sensor_type,al.level " +
          ") t group by sensor_type " +
          "</script>"
  )
  Map<String, Object> getSensorAlarmByType(@Param("cycle") String cycle,@Param("sensorType") String sensorType,
                                           @Param("startDate") LocalDate startDate);

  /**
   * 当前、周、月的维度统计传感器报警信息
   * @return
   */
  @Select("<script>" +
          "select data_point_id from data_point_configuration where sensor_id=#{sensorId}" +
          "</script>"
  )
  List<String> getpPointIdBySensorId(@Param("sensorId") String sensorId);

}
