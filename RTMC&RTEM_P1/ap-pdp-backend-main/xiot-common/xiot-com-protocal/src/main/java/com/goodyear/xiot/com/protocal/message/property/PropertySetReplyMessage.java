package com.goodyear.xiot.com.protocal.message.property;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.Message;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;
import java.util.Map;

/**
 * 〈功能概述〉<br>
 *  平台反馈属性修改
 * @className: PropertySetReplyMessage
 * @package: com.goodyear.xiot.com.protocal.message.property
 * @author: fred
 * @date: 2021/11/9 8:45
 */
@Data
@ToString(callSuper = true)
public class PropertySetReplyMessage extends Message implements Serializable {

    private Map<String, Object> properties;

    @Override
    public Type getType() {
        return Type.MODEL_PROPERTY_SET_REPLY;
    }
}
