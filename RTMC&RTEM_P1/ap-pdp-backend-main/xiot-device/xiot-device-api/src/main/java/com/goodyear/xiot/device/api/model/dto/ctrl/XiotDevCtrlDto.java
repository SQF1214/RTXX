package com.goodyear.xiot.device.api.model.dto.ctrl;

import lombok.Data;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevCtrlDto
 * @package: com.goodyear.xiot.device.api.model.dto.ctrl
 * @author: fred
 * @date: 2021/12/27 9:13
 */
@Data
public class XiotDevCtrlDto {

    private String tenantId;
    private String messageId;
    private String productNo;
    private String deviceNo;
    private Long timestamp;
    private String type;
}
