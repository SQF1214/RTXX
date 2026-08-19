package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineReqVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineReqVo2;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineVo;
import com.goodyear.xiot.device.srv.entity.XiotDevOffline;

import java.io.IOException;

/**
 * <p>
 * 设备离线记录表 服务类
 * </p>
 *
 * @author 余卫青
 * @since 2023-12-07
 */
public interface XiotDevOfflineService extends IService<XiotDevOffline> {
    /**
     *
     * @param resqVo 传入的时间为格林时间，需要转成UTC时间
     * @param page
     * @return
     * @throws IOException
     */
    Page<XiotDevOfflineVo> pageByDateTime(XiotDevOfflineReqVo resqVo, Page<XiotDevOfflineVo> page) throws IOException;

    Page<XiotDevOfflineVo> pageByDate(XiotDevOfflineReqVo2 resqVo, Page<XiotDevOfflineVo> page) throws IOException;
}
