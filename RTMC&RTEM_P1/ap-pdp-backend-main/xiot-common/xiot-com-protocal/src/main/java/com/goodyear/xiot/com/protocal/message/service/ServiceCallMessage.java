package com.goodyear.xiot.com.protocal.message.service;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.Message;
import lombok.Data;
import lombok.ToString;

import java.util.Map;

/**
 * 〈功能概述〉<br>
 *  平台向设备发起服务请求
 *     serviceId： 为服务标识ID
 *     params:     为服务参数
 * @className: ServiceCallMessage
 * @package: com.goodyear.xiot.com.protocal.message.service
 * @author: fred
 * @date: 2021/11/9 8:54
 */
@Data
@ToString(callSuper = true)
public class ServiceCallMessage extends Message {

    private String serviceId;

    private Map<String, Object> params;

    @Override
    public Type getType() {
        return Type.MODEL_SERVICE_CALL;
    }
}
