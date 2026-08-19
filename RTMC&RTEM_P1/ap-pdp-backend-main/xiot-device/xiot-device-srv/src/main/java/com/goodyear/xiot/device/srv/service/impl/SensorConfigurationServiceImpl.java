

package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.mapper.SensorConfigurationMapper;
import com.goodyear.xiot.device.srv.service.SensorConfigurationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * <p>
 * 传感器配置信息表 服务实现类
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class SensorConfigurationServiceImpl extends ServiceImpl<SensorConfigurationMapper, SensorConfiguration> implements SensorConfigurationService {

}
