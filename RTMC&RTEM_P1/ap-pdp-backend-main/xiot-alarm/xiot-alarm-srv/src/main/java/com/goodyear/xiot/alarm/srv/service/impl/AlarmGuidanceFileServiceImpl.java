package com.goodyear.xiot.alarm.srv.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.srv.entity.AlarmGuidanceFile;
import com.goodyear.xiot.alarm.srv.mapper.AlarmGuidanceFileMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmGuidanceFileService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 指导文件表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
@Service
public class AlarmGuidanceFileServiceImpl extends ServiceImpl<AlarmGuidanceFileMapper, AlarmGuidanceFile> implements AlarmGuidanceFileService {

    @Autowired // NOSONAR
    private AlarmGuidanceFileMapper alarmGuidanceFileMapper;

    @Override
    public Page<AlarmGuidanceFile> pageByData(String fileName, Page<AlarmGuidanceFile> page,String type) {
        return alarmGuidanceFileMapper.pageByData(page,fileName,type);
    }
}
