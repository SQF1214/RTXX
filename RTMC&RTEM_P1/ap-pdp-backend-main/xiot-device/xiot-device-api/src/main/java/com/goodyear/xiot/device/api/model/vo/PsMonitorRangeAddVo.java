package com.goodyear.xiot.device.api.model.vo;

import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/10/30 16:31
 **/
@Data
public class PsMonitorRangeAddVo {
    @NotNull(message = "片区id不能为空", groups = UpdateValidate.class)
    private Long monitorRangeId;
    @NotNull(message = "片区父id不能为空", groups = InsertValidate.class)
    private Long rangeParentId;
    @NotBlank(message = "片区名称不能为空")
    private String monitorRangeName;
    private Double area;
}
