package com.goodyear.xiot.device.srv.service;

import com.goodyear.xiot.device.srv.entity.XiotDevShare;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.Map;

/**
 * <p>
 * http接口共享表 服务类
 * </p>
 *
 * @author 余卫青
 * @since 2023-12-08
 */
public interface XiotDevShareService extends IService<XiotDevShare> {

    Map<String,XiotDevShare> getShareSecret();

}
