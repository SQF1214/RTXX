package com.goodyear.xiot.device.api.model.dto;

import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/18 11:11
 * 修改设备属性值模型
 **/
@Data
public class XiotDevicePropDto implements Serializable {
    @NotNull
    private String deviceNo;
    @NotNull
    private String prodNo;
    private String keyword;
    @NotNull(groups = InsertValidate.class)
    @NotNull(groups = UpdateValidate.class)
    private String sign;
    @NotNull(groups = UpdateValidate.class)
    private Object value;
    private Map<String,Object> desired;


}
