package com.goodyear.xiot.alarm.api.model.vo;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * @author : TT
 * @date : 2025-07-21
 * @description :
 **/
@Data
public class AlarmLogVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 策略级别 1:一般  2:紧急  3:严重
     */
    private String level;
    /**
     * 状态  1：待确认，2：已确认，3：待关闭，4：已关闭
     */
    private String status;
    /**
     * 区域
     */
    private String area;
    /**
     * 设备名称
     */
    private String equipmentName;
    /**
     * 部件名称
     */
    private String equipmentPartName;
    /**
     * 子部件名称
     */
    private String subPartName;

    private LocalDate startTime;
    private LocalDate endTime;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private Long userId;
    private Long failureModeId;
    private String failureModeName;
    private String search;
}
