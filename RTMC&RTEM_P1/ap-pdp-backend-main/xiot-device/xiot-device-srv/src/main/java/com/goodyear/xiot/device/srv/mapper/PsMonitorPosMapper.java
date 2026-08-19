package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPosVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevTagRelVo;
import com.goodyear.xiot.device.srv.base.dto.PosExportDto;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * <p>
 * 设备检测点位表 Mapper 接口
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-11
 */
public interface PsMonitorPosMapper extends BaseMapper<PsMonitorPos> {
    @Select("select pos.*, monitor_range_name, range_type as systemtype, (select count(id) from xiot_dev_device device where device.pos_id = pos.pos_id and device.is_delete = 0) device_sum from ps_monitor_pos pos left join ps_monitor_range on pos.monitor_range_id = ps_monitor_range.monitor_range_id  ${ew.customSqlSegment}")
    Page<PsMonitorPosVo> getPage(Page<PsMonitorPos> page, @Param(Constants.WRAPPER) Wrapper<PsMonitorPos> qw);


    @Select("select pos.*, range3.range_type as systemtype, range3.monitor_range_name wsLvel3, range2.monitor_range_name wsLvel2, range1.monitor_range_name wsLvel1, (select count(id) from xiot_dev_device device where device.pos_id = pos.pos_id and device.is_delete = 0) device_sum, (select group_concat(prod_name) from (select prod_name from xiot_dev_device device left join xiot_dev_prod prod on device.prod_id = prod.prod_id where device.pos_id = pos.pos_id and device.is_delete = 0 and prod.is_delete = 0 group by prod_name) t) as prod_names from ps_monitor_pos pos left join ps_monitor_range range3 on pos.monitor_range_id = range3.monitor_range_id left join ps_monitor_range range2 on range3.range_parent_id = range2.monitor_range_id left join ps_monitor_range range1 on range2.range_parent_id = range1.monitor_range_id ${ew.customSqlSegment}")
    List<PosExportDto> getExportPos(@Param(Constants.WRAPPER) Wrapper<PsMonitorPos> qw);

    /**
     * =查询被删除的监测点位
     *
     * @param posId
     * @return
     */
    @Select("select * from ps_monitor_pos where pos_id=#{posId} and is_delete=1")
    PsMonitorPos getByIdWithoutDelete(String posId);

    /**
     * 恢复逻辑删除的数据
     *
     * @param posId
     * @return
     */
    @Update("update ps_monitor_pos set is_delete=0 where pos_id=#{posId}")
    Integer updateByIdWithoutDelete(String posId);

    @Select("select pos_id, pos_name, id as tag_rel_id from ps_monitor_pos pos join xiot_dev_tag_rel tagrel on pos.pos_id = tagrel.rel_id ${ew.customSqlSegment}")
    Page<PsMonitorPosVo> findByTagId(Page<XiotDevTagRelVo> page, @Param(Constants.WRAPPER) Wrapper<PsMonitorPos> qw);

}
