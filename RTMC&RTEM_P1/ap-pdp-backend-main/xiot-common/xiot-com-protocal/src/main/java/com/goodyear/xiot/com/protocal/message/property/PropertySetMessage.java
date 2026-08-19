package com.goodyear.xiot.com.protocal.message.property;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.Message;
import lombok.Data;
import lombok.ToString;

import java.util.Map;

/**
 * 〈功能概述〉<br>
 *  平台下发修改设备属性
 * @className: PropertySetMessage
 * @package: com.goodyear.xiot.com.protocal.message.property
 * @author: fred
 * @date: 2021/11/9 8:44
 */
@Data
@ToString(callSuper = true)
public class PropertySetMessage extends Message {

    private Map<String, Object> properties;

    @Override
    public Type getType() {
        return Type.MODEL_PROPERTY_SET;
    }
}
