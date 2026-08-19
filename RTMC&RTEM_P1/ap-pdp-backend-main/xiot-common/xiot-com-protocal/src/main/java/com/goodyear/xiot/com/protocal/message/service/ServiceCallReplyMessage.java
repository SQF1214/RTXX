package com.goodyear.xiot.com.protocal.message.service;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.Message;
import lombok.Data;
import lombok.ToString;

import java.util.Map;

/**
 * 〈功能概述〉<br>
 *     serviceId：  为服务标识ID
 *     content:     服务调用返回的内容
 * @className: ServiceCallReplyMessage
 * @package: com.goodyear.xiot.com.protocal.message.service
 * @author: fred
 * @date: 2021/11/9 8:56
 */
@Data
@ToString(callSuper = true)
public class ServiceCallReplyMessage extends Message {

    private String serviceId;

    private Map<String, Object> content;

    @Override
    public Type getType() {
        return Type.MODEL_SERVICE_CALL_REPLY;
    }
}
