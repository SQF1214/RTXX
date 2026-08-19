

package com.goodyear.xiot.device.srv.service.impl;

import com.goodyear.xiot.device.srv.service.XiotDevFirmwareService;
import com.goodyear.xiot.device.srv.entity.XiotDevFirmware;
import com.goodyear.xiot.device.srv.mapper.XiotDevFirmwareMapper;
import com.goodyear.xiot.device.srv.service.XiotDevFirmwareService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.transaction.annotation.Transactional;


/**
 * <p>
 * 设备固件包管理表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2024-02-28
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class XiotDevFirmwareServiceImpl extends ServiceImpl<XiotDevFirmwareMapper, XiotDevFirmware> implements XiotDevFirmwareService {

}
