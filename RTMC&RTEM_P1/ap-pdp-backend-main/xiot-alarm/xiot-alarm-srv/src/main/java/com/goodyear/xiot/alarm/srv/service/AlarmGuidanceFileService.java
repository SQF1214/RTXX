package com.goodyear.xiot.alarm.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.alarm.srv.entity.AlarmGuidanceFile;

/**
 * <p>
 * 指导文件表 服务类
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
public interface AlarmGuidanceFileService extends IService<AlarmGuidanceFile> {

    Page<AlarmGuidanceFile> pageByData(String fileName, Page<AlarmGuidanceFile> page,String type);
}
