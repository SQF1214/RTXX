package com.goodyear.xiot.alarm.srv.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.constant.AlarmConfigurationType;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmEnergyVo;
import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmLogDataVo;
import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmRtemCountVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.entity.AnalyzeCardConf;
import com.goodyear.xiot.alarm.srv.mapper.AlarmLogMapper;
import com.goodyear.xiot.alarm.srv.mapper.AnalyzeCardConfMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.alarm.srv.service.AnalyzeCardConfService;
import com.goodyear.xiot.base.utils.TimeUtil;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 分析卡片配置表表 服务实现类
 * </p>
 */
@Service
public class AnalyzeCardConfServiceImpl extends ServiceImpl<AnalyzeCardConfMapper, AnalyzeCardConf> implements AnalyzeCardConfService {
    @Autowired // NOSONAR
    private AnalyzeCardConfMapper analyzeCardConfMapper;

    @Override
    public Page<AnalyzeCardConf> pageByData(Page<AnalyzeCardConf> page, AnalyzeCardConf analyzeCardConf) {
        return analyzeCardConfMapper.pageByData(page,analyzeCardConf);
    }


}
