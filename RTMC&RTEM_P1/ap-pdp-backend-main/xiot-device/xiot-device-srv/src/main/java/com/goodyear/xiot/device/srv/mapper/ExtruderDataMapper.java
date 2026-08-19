package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.entity.ExtruderData;
import com.goodyear.xiot.device.srv.entity.ExtruderStatus;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 挤出机状态相关数据表 Mapper 接口
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
public interface ExtruderDataMapper extends BaseMapper<ExtruderData> {


  /**
   * 统计前一天的数据
   */
  @Select({
          "<script>",
          "SELECT id " ,
          "FROM extruder_data " ,
          "WHERE end_time &gt;= CONCAT(#{dateTime}, ' 00:00:00')" ,
          "</script>"
  })
  List<Long> countByDate(@Param("dateTime") LocalDate dateTime);


  /**
   * 根据日期统计数据id
   */
  @Select({
          "<script>",
          "SELECT id " ,
          "FROM extruder_data " ,
          "WHERE date(start_time) = #{calculationTime}" ,
          "</script>"
  })
  List<Long> listIdsBydate(@Param("calculationTime") LocalDate calculationTime);

  /**
   * 小停机明细数据查询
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
  Page<ExtruderData> getExtruderDataForPage(Page<ExtruderData> page,
                                              @Param("startTime") LocalDateTime startTime,
                                              @Param("endTime") LocalDateTime endTime);

}
