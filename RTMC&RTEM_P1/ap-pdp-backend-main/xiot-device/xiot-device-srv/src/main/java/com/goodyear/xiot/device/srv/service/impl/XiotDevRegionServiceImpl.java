package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.api.model.dto.XiotDevRegionDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevRegionVo;
import com.goodyear.xiot.device.srv.entity.XiotDevRegion;
import com.goodyear.xiot.device.srv.entity.XiotDevRegionDevice;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionMapper;
import com.goodyear.xiot.device.srv.service.XiotDevRegionService;
import com.goodyear.xiot.device.srv.util.PageUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import javax.annotation.Resource;

/**
 * <p>
 * 设备区域表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Service
public class XiotDevRegionServiceImpl extends ServiceImpl<XiotDevRegionMapper, XiotDevRegion> implements XiotDevRegionService {

    @Resource
    private XiotDevRegionDeviceMapper regionDeviceMapper;

    @Override
    public Page<XiotDevRegionVo> getPage(Page<XiotDevRegionDto> page, Wrapper<XiotDevRegion> qw) {
        page = this.baseMapper.getPage(page, qw);
        return PageUtils.init(page, XiotDevRegionVo::new);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRegion(Long regionId) {
        Integer count = regionDeviceMapper.selectCount(Wrappers.<XiotDevRegionDevice>lambdaQuery()
                .eq(XiotDevRegionDevice::getRegionId, regionId));
        Assert.isTrue(count == 0, "删除区域失败：区域下存在绑定设备无法删除");
        this.baseMapper.deleteById(regionId);
    }
}
