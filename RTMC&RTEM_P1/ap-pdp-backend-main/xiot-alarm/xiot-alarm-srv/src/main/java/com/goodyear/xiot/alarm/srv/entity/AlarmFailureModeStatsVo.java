package com.goodyear.xiot.alarm.srv.entity;

import java.io.Serializable;
import lombok.Data;

/**
 * @author TT
 */
@Data
public class AlarmFailureModeStatsVo implements Serializable {


    private Long failureModeId;
    private String failureModeName;
    private Integer failureCount;
    private Integer totalFailureCount;
    private Double failurePercent;
    private String failureModeDescription;
    private String sensorType;
    private String repairMethod;
}