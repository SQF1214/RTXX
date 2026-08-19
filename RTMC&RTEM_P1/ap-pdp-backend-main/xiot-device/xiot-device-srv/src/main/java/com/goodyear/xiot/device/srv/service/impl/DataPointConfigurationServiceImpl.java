

package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import com.goodyear.xiot.device.srv.mapper.DataPointConfigurationMapper;
import com.goodyear.xiot.device.srv.service.DataPointConfigurationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * <p>
 * 采集点配置信息表 服务实现类
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class DataPointConfigurationServiceImpl extends ServiceImpl<DataPointConfigurationMapper, DataPointConfiguration> implements DataPointConfigurationService {

}
