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
public class DeviceHistoryResVo2 {
    @NotBlank(message = "产品编码不能为空")
    private String prodNo;
    @NotBlank(message = "设备编码不能为空")
    private String devNo;
    @NotNull
    private LocalDate start;
    @NotNull
    private LocalDate end;
    // 查询类型 实时：real 日统计：day 月统计：month 年统计：month
    @NotNull
    private String type = "real";


}
