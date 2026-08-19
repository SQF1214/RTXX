package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.XiotDevRegionDto;
import com.goodyear.xiot.device.srv.entity.XiotDevRegion;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 设备区域表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevRegionMapper extends BaseMapper<XiotDevRegion> {
    @Select(" select * from xiot_dev_region ${ew.customSqlSegment}")
    Page<XiotDevRegionDto> getPage(Page<XiotDevRegionDto> page, @Param(Constants.WRAPPER) Wrapper<XiotDevRegion> qw);


}
