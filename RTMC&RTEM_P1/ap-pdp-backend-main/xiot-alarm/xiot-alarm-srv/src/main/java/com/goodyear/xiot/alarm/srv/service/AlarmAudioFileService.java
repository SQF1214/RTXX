package com.goodyear.xiot.alarm.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile;
import com.goodyear.xiot.alarm.srv.entity.AlarmGuidanceFile;

/**
 * <p>
 * 报警音源配置表 服务类
 * </p>
 *
 */
public interface AlarmAudioFileService extends IService<AlarmAudioFile> {

    Page<AlarmAudioFile> pageByData(Page<AlarmAudioFile> page,String search);
}
