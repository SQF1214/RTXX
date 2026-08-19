package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/17 14:09
 * 导入其他设备上报的历史数据到es中，中山专用
 **/
@Data
public class ImportDto {
    private String devNo;
    private LocalDateTime collectTime;
    //电压
    private Float dc;
    //信号强度
    private Integer xhqd;
    //设备温度
    private Float temperature;
    //设备湿度
    private Float sbsd;
    //水深
    private Float ss;
}
