package com.goodyear.xiot.alarm.srv.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile;
import com.goodyear.xiot.alarm.srv.entity.AlarmGuidanceFile;
import com.goodyear.xiot.alarm.srv.mapper.AlarmAudioFileMapper;
import com.goodyear.xiot.alarm.srv.mapper.AlarmGuidanceFileMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmAudioFileService;
import com.goodyear.xiot.alarm.srv.service.AlarmGuidanceFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 报警音源配置表 服务实现类
 * </p>
 */
@Service
public class AlarmAudioFileServiceImpl extends ServiceImpl<AlarmAudioFileMapper, AlarmAudioFile> implements AlarmAudioFileService {

    @Autowired // NOSONAR
    private AlarmAudioFileMapper alarmAudioFileMapper;

    @Override
    public Page<AlarmAudioFile> pageByData(Page<AlarmAudioFile> page,String search) {
        return alarmAudioFileMapper.pageByData(page,search);
    }
}
