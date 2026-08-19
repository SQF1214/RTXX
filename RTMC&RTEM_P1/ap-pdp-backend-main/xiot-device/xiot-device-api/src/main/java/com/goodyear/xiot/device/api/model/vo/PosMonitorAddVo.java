package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/10/19 10:25
 **/
@Data
public class PosMonitorAddVo {

    @NotNull
    private String posId;
    @NotBlank
    private String posName;

    private String monitorObj;

    private String monitorIndex;

    private String nodeId;
    private String nodeCode;

    private Double posX;

    private Double posY;

    @NotNull
    private Double lon;
    @NotNull
    private Double lat;
    @NotBlank
    private Long monitorRangeId;

    private String streetName;

    private String road;

    private String description;

    private String remark;

    @NotNull
    private Float y0000z;
    @NotNull
    private Float y0000h;

}
