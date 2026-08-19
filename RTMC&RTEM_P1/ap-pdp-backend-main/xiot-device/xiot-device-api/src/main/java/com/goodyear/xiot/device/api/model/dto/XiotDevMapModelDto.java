package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * @program: xiot_platform
 * @description:地图设备物模型Vo
 * @author: hcy
 * @create: 2021-01-18 15:12
 * 地图上的设备要显示的属性
 */

@Data
public class XiotDevMapModelDto {
    @NotNull
    private String sign;
    /**
     * 数据项名称
     */
    @NotNull
    private String name;

}