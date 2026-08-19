package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.PmSettingVo;
import com.goodyear.xiot.device.srv.entity.ExtruderStatus;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 挤出机停机数据表 Mapper 接口
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
public interface ExtruderStatusMapper extends BaseMapper<ExtruderStatus> {

  /**
   * 查询数据库最新的一条停机数据
   * @return 分页后的数据列表
   */
  @Select({
          "<script>",
          "select * from extruder_status order by start_time desc limit 1 ",
          "</script>"
  })
  ExtruderStatus getNewData();
  /**
   * 通过开始时间和结束时间查询
   */
  @Select({
          "<script>",
          "select * from extruder_status " ,
          " where (start_time &gt;=#{startTime} and end_time &lt;=#{endTime}) " ,
          " or (start_time &lt;=#{startTime} and end_time &gt;=#{startTime} ) " ,
          " or (start_time &lt;=#{endTime} and end_time &gt;=#{endTime})",
          " order by id desc",
          "</script>"
  })
  List<ExtruderStatus> listByTime(@Param("startTime") String startTime,@Param("endTime") String endTime);

}
