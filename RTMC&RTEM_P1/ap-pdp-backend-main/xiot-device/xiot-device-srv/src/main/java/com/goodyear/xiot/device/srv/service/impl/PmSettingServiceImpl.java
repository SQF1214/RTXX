

package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.mapper.PmSettingMapper;
import com.goodyear.xiot.device.srv.mapper.SensorConfigurationMapper;
import com.goodyear.xiot.device.srv.service.PmSettingService;
import com.goodyear.xiot.device.srv.service.SensorConfigurationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * <p>
 * 运维时间设置表 服务实现类
 * </p>
 *
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class PmSettingServiceImpl extends ServiceImpl<PmSettingMapper, PmSetting> implements PmSettingService {

}
