package com.goodyear.xiot.device.api.model.dto.ctrl;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/2/25 15:06
 * 接收从kafka property-set-reply 主题中返回的数据
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class XiotDevPropSetReplyDto extends XiotDevCtrlDto implements Serializable {
    private Map<String, Object> properties;
}
