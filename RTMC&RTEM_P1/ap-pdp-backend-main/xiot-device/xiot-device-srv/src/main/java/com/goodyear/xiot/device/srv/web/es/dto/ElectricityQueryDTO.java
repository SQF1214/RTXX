package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

import java.util.Date;

@Data
public class ElectricityQueryDTO {
    private Date startTime;
    private Date endTime;
    private String metric;
    private String type; // 支持 "year", "month", "day", "hour", "15min"
    private String index;
}