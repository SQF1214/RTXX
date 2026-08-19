package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/3/3 12:27
 * 设备服务调用模型
 **/
@Data
public class XiotDeviceCallServiceDto implements Serializable {

    @NotEmpty
    private String devNo;

    /**
     * 服务sign
     */
    @NotNull
    private String serviceSign;

    /**
     * 输入参数
     */
    private Map<String,Object> param;

    private String callBackUrl;
}
