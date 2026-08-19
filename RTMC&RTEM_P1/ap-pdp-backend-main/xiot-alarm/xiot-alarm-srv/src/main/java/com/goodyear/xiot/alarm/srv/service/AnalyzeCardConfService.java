package com.goodyear.xiot.alarm.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.alarm.srv.entity.AnalyzeCardConf;


/**
 * <p>
 * 分析卡片配置表表 服务类
 * </p>
 */
public interface AnalyzeCardConfService extends IService<AnalyzeCardConf> {

    Page<AnalyzeCardConf> pageByData(Page<AnalyzeCardConf> page, AnalyzeCardConf analyzeCardConf);
}
