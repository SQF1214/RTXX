package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/2/28 16:18
 **/
@Data
public class DevFirmwareAddVo {
    @NotNull(message = "设备类型编码不能为空")
    private Long prodId;

    @NotBlank(message = "固件包版本不能为空")
    private String version;

    @NotBlank(message = "固件包地址不能为空")
    private String url;
}
