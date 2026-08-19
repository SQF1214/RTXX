package com.goodyear.xiot.device.api.model.dto.ctrl;

import lombok.Getter;
import lombok.Setter;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/1 16:41
 **/
@Getter
@Setter
public class XiotDevStateDto extends XiotDevCtrlDto{
    /**
     * 设备状态 1在线 2 离线
     */
    private String status;

}
