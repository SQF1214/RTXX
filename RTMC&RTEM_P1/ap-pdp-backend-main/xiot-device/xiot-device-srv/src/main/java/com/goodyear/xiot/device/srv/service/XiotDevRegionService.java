package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.dto.XiotDevRegionDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevRegionVo;
import com.goodyear.xiot.device.srv.entity.XiotDevRegion;

/**
 * <p>
 * 设备区域表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevRegionService extends IService<XiotDevRegion> {
    /**
     * 区域条件分页查询
     *
     * @param page
     * @param qw
     * @return
     */
    Page<XiotDevRegionVo> getPage(Page<XiotDevRegionDto> page, Wrapper<XiotDevRegion> qw);

    /**
     * 删除区域
     *
     * @param regionId
     */
    void deleteRegion(Long regionId);


}
