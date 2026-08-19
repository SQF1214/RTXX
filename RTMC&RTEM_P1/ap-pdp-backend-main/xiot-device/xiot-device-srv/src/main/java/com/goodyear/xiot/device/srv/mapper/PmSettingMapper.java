package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.PmSettingVo;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 运维时间设置表 Mapper 接口
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
public interface PmSettingMapper extends BaseMapper<PmSetting> {

  /**
   * 分页查询运维时间设置列表
   *
   * @param page     分页对象，MyBatis Plus会自动处理分页
   * @param queryVo  查询条件
   * @return 分页后的数据列表
   */
  @Select({
          "<script>",
          "SELECT * from pm_setting ",
          "<where> 1=1 ",
          "  <if test=\"vo.startDate != null\">",
          "    AND pm_date &gt;= #{vo.startDate}",
          "  </if>",
          "  <if test=\"vo.endDate != null\">",
          "    AND pm_date &lt;= #{vo.endDate}",
          "  </if>",
          "</where>",
          "ORDER BY id desc",
          "</script>"
  })
  Page<PmSetting> pagePmSetting(Page<PmSetting> page, @Param("vo") PmSettingVo queryVo);
  /**
   * 通过日期查询运维时间设置
   */
  @Select({
          "<script>",
          "SELECT * from pm_setting where pm_date=#{pmDate} ",
          "limit 1",
          "</script>"
  })
  PmSetting getPmSettingByDate(@Param("pmDate") String pmDate);

}
