package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * @program: xiot_platform
 * @description:地图设备请求vo
 * @author: hcy
 * @create: 2021-01-12 14:27
 */
@Data
public class XiotDevMapRequestVo extends XiotDevDeviceVo {

    /**
     * 状态
     * 设备状态:  0:全部  1:在线 2:离线 3:告警
     */
    @NotNull(message = "type不能为空")
    private Long type;


}