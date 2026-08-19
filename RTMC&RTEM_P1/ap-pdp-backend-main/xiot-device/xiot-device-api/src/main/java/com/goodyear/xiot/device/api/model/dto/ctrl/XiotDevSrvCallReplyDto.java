package com.goodyear.xiot.device.api.model.dto.ctrl;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.Map;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevSrvCallReplyDto
 * @package: com.goodyear.xiot.device.api.model.dto.ctrl
 * @author: fred
 * @date: 2021/12/27 8:34
 * 接收从kafka service-call-reply 主题中返回的数据
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class XiotDevSrvCallReplyDto extends XiotDevCtrlDto implements Serializable {
    private String serviceId;
    private Map<String, Object> content;
}
