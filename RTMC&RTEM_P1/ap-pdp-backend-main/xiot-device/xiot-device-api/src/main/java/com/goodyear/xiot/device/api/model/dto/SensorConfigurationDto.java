package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 传感器数据查询返回
 **/
@Data
public class SensorConfigurationDto {
    private String sensorId;
    private String sensorName;
    private String sensorType;
    private String sapFunctionalLocation;
    private String subPartId;
    private String position;
    private String alarmLogId;
    private String level;
    private String status;
    private String alarmData;
    private String latestData;
    private Long userId;
    private LocalDateTime createTime;
    private LocalDateTime recoveryTime;
    private String subPartName;
    private String name;
}
