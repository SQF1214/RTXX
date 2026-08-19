package com.goodyear.xiot.device.srv.web.share.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/19 14:48
 **/
@Data
public class DeviceHistoryShareResVo {
    @NotEmpty(message = "设备编号为数组，且不能为空")
    private List<String> devNos;
    //辅助查询的一个字段
    private String prodNo;
    @NotNull
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private LocalDateTime start;

    @NotNull
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private LocalDateTime end;

    private List<String> signs;
    private Map<String, XiotDevDeviceDto> dtoMap;
    // 查询类型 实时：real 日统计：day 月统计：month 年统计：year
    private String type = "real";


}
