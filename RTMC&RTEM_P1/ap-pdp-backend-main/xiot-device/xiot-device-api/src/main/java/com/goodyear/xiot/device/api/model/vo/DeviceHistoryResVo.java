package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/19 14:48
 **/
@Data
public class DeviceHistoryResVo {
    @NotBlank(message = "产品编码不能为空")
    private String prodNo;
    @NotBlank(message = "设备编码不能为空")
    private String devNo;
    @NotBlank(message = "属性标识不能为空")
    private String sign;
    //1 查询最近一天  2 查询最近三天  3 查询最近七天
    @NotNull(message = "查询类型不能为空")
    private Integer type;

}
