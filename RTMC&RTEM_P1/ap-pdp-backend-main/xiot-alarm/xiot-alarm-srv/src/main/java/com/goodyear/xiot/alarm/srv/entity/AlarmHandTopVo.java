package com.goodyear.xiot.alarm.srv.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * <p>
 * 报警处置数据图表
 * </p>
 */
@Data
public class AlarmHandTopVo {

    private String name;
    private Long cTotal;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    private Long alarmLogId;
    private Long c2;
    private Long c4;
    private Long c5;


}
