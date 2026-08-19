package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/18 14:58
 * 设备属性上报从hisdata查询的返回模型
 **/
@Data
public class DevicePropVo {
    private String name;
    private String sign;
    private Object value;
    private String type;
    private String unit;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime time;
    private List<DevicePropVo> struts = new ArrayList<>();

}
