package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/1/3 17:21
 **/
@Data
public class PosTransAddVo {
    @NotNull
    private Long devId;
    @NotEmpty
    private String targetPosId;
    private String description;

}
