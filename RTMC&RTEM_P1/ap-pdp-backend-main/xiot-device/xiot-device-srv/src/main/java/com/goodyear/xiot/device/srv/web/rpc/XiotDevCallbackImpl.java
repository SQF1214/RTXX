package com.goodyear.xiot.device.srv.web.rpc;

import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.api.model.dto.XiotDeviceCallServiceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevicePropDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.api.service.IDevCallback;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;

import javax.annotation.Resource;
import java.util.concurrent.CompletableFuture;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/2/21 15:41
 **/
@DubboService
@Slf4j
public class XiotDevCallbackImpl implements IDevCallback {

    @Resource
    private XiotDevDeviceService deviceService;

    @Override
    public CompletableFuture<XiotDevPropSetReplyDto> propertySetReply(XiotDevicePropDto propDto) {
        log.info("设备属性反控进入回调，参数={}", propDto);
        return deviceService.controlDeviceRpc(propDto);
    }

    @Override
    public CompletableFuture<XiotDevSrvCallReplyDto> serviceSetReply(XiotDeviceCallServiceDto serviceDto) {
        log.info("设备服务调用进入回调，参数={}", serviceDto);
        return deviceService.callServiceBySignRpc(serviceDto);
    }

}
