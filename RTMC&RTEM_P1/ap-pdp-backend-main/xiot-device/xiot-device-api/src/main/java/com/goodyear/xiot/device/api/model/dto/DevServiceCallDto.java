package com.goodyear.xiot.device.api.model.dto;

import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/15 15:32
 **/
@Data
public class DevServiceCallDto {
    //1 查询调用  2 设置调用
    @NotNull
    private Integer callType;
    @NotEmpty
    private List<String> devNos;
    private LocalDate start;
    private LocalDate end;
    @NotEmpty(groups = InsertValidate.class)
    private List<String> command;

}
