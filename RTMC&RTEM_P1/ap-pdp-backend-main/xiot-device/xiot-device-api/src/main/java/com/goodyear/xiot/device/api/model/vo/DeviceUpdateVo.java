package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/18 9:31
 **/
@Data
public class DeviceUpdateVo {
    @NotNull
    private Long devId;
    @NotNull
    private String devName;
    private String devKey;
    private String salt;
    private String position;
    private String posId;
    private String extraFields;
    private LocalDate reportDate;
    private String assetCode;
    private Boolean isLj;
    private String devAccessMode;
    private String simNum;
    private String operator;

}
