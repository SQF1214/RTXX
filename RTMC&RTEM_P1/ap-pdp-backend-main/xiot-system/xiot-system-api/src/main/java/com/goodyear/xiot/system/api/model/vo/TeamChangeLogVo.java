package com.goodyear.xiot.system.api.model.vo;

import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * <p>
 * 班组切换日志表
 * </p>
 */
@Data
@ToString
public class TeamChangeLogVo {


    private String teamName;


    /**
     *当前班组工作开始时间（创建时间）
     */
    private LocalDateTime startTime;

    /**
     *当前班组工作开始时间（创建时间）
     */
    private LocalDateTime endTime;


}
