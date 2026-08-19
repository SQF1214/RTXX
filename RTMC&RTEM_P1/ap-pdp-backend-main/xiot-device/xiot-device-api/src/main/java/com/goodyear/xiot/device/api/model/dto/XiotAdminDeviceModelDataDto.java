package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * @author 余卫青
 * @version 1.0
 * @description  从旧代码迁移过来的，供analysis模块查询上报的属性数据 模型
 */
@Data
public class XiotAdminDeviceModelDataDto {

    @NotBlank
    private String prodNo;

    @NotBlank
    private String devNo;

    @NotBlank
    private String metric;

    @NotBlank
    private String  type;

}
