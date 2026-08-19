package com.goodyear.xiot.device.api.model.dto.ctrl;

import com.alibaba.fastjson.JSONObject;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Map;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevPropertyDto
 * @package: com.goodyear.xiot.device.api.model.dto
 * @author: fred
 * @date: 2021/12/27 8:32
 * 接收从kafka property-post主题中返回的数据
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class XiotDevPropertyDto extends XiotDevCtrlDto {
    /**
     * 属性sign和属性值
     */
    private Map<String, Object> properties;
    /**
     * 物模型属性定义
     */
    private Map<String, JSONObject> metaData;
}
