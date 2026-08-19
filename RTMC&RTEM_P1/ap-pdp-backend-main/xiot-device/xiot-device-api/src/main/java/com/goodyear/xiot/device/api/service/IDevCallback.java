package com.goodyear.xiot.device.api.service;

import com.goodyear.xiot.device.api.model.dto.XiotDeviceCallServiceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDeviceCallServiceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevicePropDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;

import java.util.concurrent.CompletableFuture;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/2/21 15:36
 * 异步调用rpc接口
 **/
public interface IDevCallback {
    /**
     * 设备属性反控rpc接口
     *
     * @param propDto
     * @return
     */
    CompletableFuture<XiotDevPropSetReplyDto> propertySetReply(XiotDevicePropDto propDto);

    /**
     * 设备服务调用rpc接口
     *
     * @param serviceDto
     * @return
     */
    CompletableFuture<XiotDevSrvCallReplyDto> serviceSetReply(XiotDeviceCallServiceDto serviceDto);


}
