package com.goodyear.xiot.alarm.api.model.vo;

import lombok.Data;

@Data
public class XiotAlarmLogDataVo {
    private String sku;
    private String potNumber;
    private String currentEnergy;
    private String avgEnergy;
}
