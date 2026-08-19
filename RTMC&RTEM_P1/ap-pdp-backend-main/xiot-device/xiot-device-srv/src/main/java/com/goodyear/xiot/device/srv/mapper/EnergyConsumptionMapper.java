package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.PmSettingVo;
import com.goodyear.xiot.device.srv.entity.EnergyConsumption;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 能耗预计设置表 Mapper 接口
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
public interface EnergyConsumptionMapper extends BaseMapper<EnergyConsumption> {

  /**
   * 分页查询能耗预计设置表
   *
   * @param page     分页对象，MyBatis Plus会自动处理分页
   * @param search  查询条件
   * @return 分页后的数据列表
   */
  @Select({
          "<script>",
          "SELECT * from energy_consumption ",
          "<where> 1=1 ",
          "  <if test=\"search != null\">",
          "    AND type = #{search}",
          "  </if>",
          "</where>",
          "ORDER BY id desc",
          "</script>"
  })
  Page<EnergyConsumption> pageEnergyConsumption(Page<EnergyConsumption> page, @Param("search") String search);

  /**
   * 查询sku近三十日平均能耗
   *
   */
  @Select({
          "<script>",
          "select energy from sku_avg_energy_table " ,
          "where sku=#{sku} " ,
          "order by end_date desc limit 1",
          "</script>"
  })
  BigDecimal getSkuEnergyForMonth(@Param("sku") String sku);



  @Select({
          "<script>",
          "select * from sku_avg_energy_table where end_date = (select max(end_date) from sku_avg_energy_table)" ,
          "</script>"
  })
  List<SkuAvgEnergyTable> listSkuAvgNew();
}
