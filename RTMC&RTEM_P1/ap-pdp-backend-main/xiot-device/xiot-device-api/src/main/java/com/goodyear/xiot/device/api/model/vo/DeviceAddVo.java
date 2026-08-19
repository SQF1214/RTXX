package com.goodyear.xiot.device.api.model.vo;

import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2021/12/31 9:35
 * 设备新增模型
 **/
@Data
public class DeviceAddVo {
    @NotNull(message = "产品ID不能为空", groups = InsertValidate.class)
    private Long prodId;
    @NotNull(message = "设备名称不能为空", groups = InsertValidate.class)
    private String devName;
    @NotNull(message = "设备编码不能为空", groups = InsertValidate.class)
    private String devNo;
    private String devKey;
    private String salt;
    private Long regionId;
    private String position;
    private Long gatewayId;
    private String posId;
    private LocalDate reportDate;
    private String extraFields;
    private String assetCode;
    private Boolean isLj;
    //中山：设备入网方式
    private String devAccessMode;
    private String simNum;
    private String operator;
}
