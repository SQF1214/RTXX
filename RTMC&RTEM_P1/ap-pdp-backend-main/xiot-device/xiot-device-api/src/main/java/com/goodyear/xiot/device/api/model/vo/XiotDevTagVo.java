package com.goodyear.xiot.device.api.model.vo;

import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class XiotDevTagVo {


    @NotNull(message = "主键不能为空", groups = UpdateValidate.class)
    private Long id;
    @NotNull(message = "标签Key不能为空", groups = InsertValidate.class)
    private String tagKey;
    @NotNull(message = "标签value 不能为空", groups = InsertValidate.class)
    private String tagValue;
    @NotNull(message = "标签类型 不能为空", groups = InsertValidate.class)
    private String tagType;
}
