package com.goodyear.xiot.alarm.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfiguration;
import com.goodyear.xiot.alarm.srv.mapper.AlarmConfigurationMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 报警配置表 服务实现类
 * </p>
 */
@Service
public class AlarmConfigurationServiceImpl extends ServiceImpl<AlarmConfigurationMapper, AlarmConfiguration> implements AlarmConfigurationService {


}