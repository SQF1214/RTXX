package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/19 14:48
 **/
@Data
public class DeviceHistoryResVo3 {
    @NotEmpty(message = "设备编号为数组，且不能为空")
    private List<String> devNos;
    //辅助查询的一个字段
    private String prodNo;
    @NotNull
    //@JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate start;

    @NotNull
    //@JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate end;

    private List<String> signs;
    private Map<String, XiotDevDeviceDto> dtoMap;

}
