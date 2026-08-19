package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/1/9 15:28
 **/
@Data
public class AlarmGetLogDto {
    /**
     * 策略级别 1:一般  2:紧急  3:严重
     */
    private String level;
    /**
     * 是否确认 false:否 true:是
     */
    private Boolean isConfirmed;

    private String keyword;
    private LocalDate startTime;
    private LocalDate endTime;
    private String devNo;
}
