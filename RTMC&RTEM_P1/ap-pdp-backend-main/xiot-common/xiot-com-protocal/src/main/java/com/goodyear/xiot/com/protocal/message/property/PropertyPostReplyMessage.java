package com.goodyear.xiot.com.protocal.message.property;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.Message;
import lombok.Data;
import lombok.ToString;

/**
 * 〈功能概述〉<br>
 *  平台返回设备上报属性值
 * @className: PropertyPostReplyMessage
 * @package: com.goodyear.xiot.com.protocal.message.property
 * @author: fred
 * @date: 2021/11/9 8:41
 */
@Data
@ToString
public class PropertyPostReplyMessage extends Message {

    @Override
    public Type getType() {
        return Type.MODEL_PROPERTY_POST_REPLY;
    }
}
