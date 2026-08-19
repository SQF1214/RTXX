package com.goodyear.xiot.access.dto;

import lombok.Data;

@Data
public class VibData {
    private String time;
    private String channel;
    private String location;
    private String result1;
    private String result2;

    private Double result3;
    private Double alarm1;
    private Double alarm2;
}
