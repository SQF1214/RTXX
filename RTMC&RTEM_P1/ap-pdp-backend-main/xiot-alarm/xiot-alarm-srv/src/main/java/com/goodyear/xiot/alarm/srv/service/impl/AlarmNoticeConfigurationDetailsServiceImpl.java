package com.goodyear.xiot.alarm.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.alarm.srv.entity.AlarmNoticeConfiguration;
import com.goodyear.xiot.alarm.srv.entity.AlarmNoticeConfigurationDetails;
import com.goodyear.xiot.alarm.srv.mapper.AlarmNoticeConfigurationDetailsMapper;
import com.goodyear.xiot.alarm.srv.mapper.AlarmNoticeConfigurationMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmNoticeConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmNoticeConfigurationService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 报警通知配置详情表 服务实现类
 * </p>
 */
@Service
public class AlarmNoticeConfigurationDetailsServiceImpl extends ServiceImpl<AlarmNoticeConfigurationDetailsMapper,
        AlarmNoticeConfigurationDetails> implements AlarmNoticeConfigurationDetailsService {


}