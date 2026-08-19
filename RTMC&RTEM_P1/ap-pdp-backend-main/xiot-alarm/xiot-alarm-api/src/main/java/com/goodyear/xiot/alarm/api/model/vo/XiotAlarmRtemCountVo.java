package com.goodyear.xiot.alarm.api.model.vo;


import lombok.Data;

@Data
public class XiotAlarmRtemCountVo {
    /**
     * 告警类型名称
     */
    private String alarmTypeName;
    /**
     * 告警数量
     */
    private Integer num;
    /**
     * 一般告警数量
     */
    private Integer generalNum;
    /**
     * 严重告警数量
     */
    private Integer seriousNum;
}
