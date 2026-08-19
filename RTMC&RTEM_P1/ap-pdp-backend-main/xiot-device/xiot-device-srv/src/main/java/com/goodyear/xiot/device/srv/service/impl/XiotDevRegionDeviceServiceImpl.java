package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.XiotDevRegionDevice;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionDeviceMapper;
import com.goodyear.xiot.device.srv.service.XiotDevRegionDeviceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 设备区域表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class XiotDevRegionDeviceServiceImpl extends ServiceImpl<XiotDevRegionDeviceMapper, XiotDevRegionDevice> implements XiotDevRegionDeviceService {

}
