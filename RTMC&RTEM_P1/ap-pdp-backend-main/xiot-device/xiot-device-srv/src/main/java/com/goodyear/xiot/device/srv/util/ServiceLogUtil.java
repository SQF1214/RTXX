package com.goodyear.xiot.device.srv.util;

import cn.hutool.core.lang.Snowflake;
import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallMessage;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/28 10:07
 **/
public class ServiceLogUtil {
    private static Snowflake snowflake = new Snowflake();

    public static String getMessageId() {
        return snowflake.nextIdStr();
    }

    public static void sendSuccessRecord(Message msg,Integer srvType) {
        if (msg instanceof ServiceCallMessage) {
            ServiceCallMessage serviceCallMessage = (ServiceCallMessage) msg;
            XiotDevServiceLog serviceLog = new XiotDevServiceLog();
            serviceLog.setTraceId(serviceCallMessage.getMessageId());
            serviceLog.setServiceSign(serviceCallMessage.getServiceId());
            serviceLog.setInputData(JSON.toJSONString(serviceCallMessage.getParams()));
            serviceLog.setType(DeviceConstant.SERVICE_LOG_NOT_COMPLETE_TYPE);
            serviceLog.setDevNo(serviceCallMessage.getDeviceNo());
            serviceLog.setProdNo(serviceCallMessage.getProductNo());
            serviceLog.setSrvType(srvType);
            serviceLog.setCreateBy(BizContext.getUserId());
            serviceLog.insert();
        }
    }
}
