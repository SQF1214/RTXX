package com.goodyear.xiot.alarm.api.model.constant;

public interface AlarmBizConstant {


    /**
     * 告警级别:一般
     */
    String ALARM_LEVEL_COMMON = "1";
    /**
     * 告警级别:紧急
     */
    String ALARM_LEVEL_URGENT = "2";
    /**
     * 告警级别:严重
     */
    String ALARM_LEVEL_SERIOUS = "3";

    /**
     * 告警已确认
     */
    Boolean ALARM_CONFIRMED_YES = true;
    /**
     * 告警是未确认
     */
    Boolean ALARM_CONFIRMED_NO = false;

    /**
     * 状态:待确认
     */
    String ALARM_CONFIRMED_GTY_NO = "1";
    /**
     * 状态:已确认(处理中)
     */
    String ALARM_CONFIRMED_GTY_YES = "2";
    /**
     * 状态:待关闭
     */
    String ALARM_CLOSE_NO = "3";
    /**
     * 状态:已关闭
     */
    String ALARM_CLOSE_YES = "4";
}
