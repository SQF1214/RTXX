package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.goodyear.xiot.device.api.model.dto.RangeExportDto;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.web.share.vo.RangeVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 设备检测片区表 Mapper 接口
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-11
 */
public interface PsMonitorRangeMapper extends BaseMapper<PsMonitorRange> {

    /**
     * 根据排水类型进行查询
     * @param qw
     * @return
     */
    List<RangeVo> listByType(@Param(Constants.WRAPPER) LambdaQueryWrapper<PsMonitorRange> qw);

    /**
     * 根据父片区id进行查询
     * @param rangeId
     * @return
     */
    List<RangeVo> selectByRangeParentId(Long rangeId);


    List<RangeExportDto> getExportRange(String rangeType);

}
