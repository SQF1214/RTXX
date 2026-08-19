package com.goodyear.xiot.access.kafka;


import lombok.Data;
import lombok.ToString;

import java.util.Map;

/**
 * 〈功能概述〉<br>
 *  设备上报属性值
 * @className: PropertyMessage
 * @package: com.goodyear.xiot.com.protocal.message
 * @author: fred
 * @date: 2021/11/9 8:35
 */
@Data
@ToString
public class PropertyPostMessage extends Message {

    private Map<String, Object> properties;
    private String type;
    @Override
    public Type getType() {
        return Type.MODEL_PROPERTY_POST;
    }
}
