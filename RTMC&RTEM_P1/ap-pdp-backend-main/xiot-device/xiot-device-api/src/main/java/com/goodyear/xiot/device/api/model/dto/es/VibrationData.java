package com.goodyear.xiot.device.api.model.dto.es;

import lombok.Data;

import java.util.Date;

@Data
public class VibrationData {
    private String id; // ES文档ID
    private Float alarm2;
    private Float alarm1;
    private String channel;
    private String location;
    private String time; // ES原始时间字符串 "20251014_044646"
    private String deviceNo;
    private Float result3;
    private String result2;
    private String dateTime; // 解析后的日期时间
    private String productNo;
    private String result1;
    private Long timestamp; // ES中的时间戳

    public VibrationData() {}
}
