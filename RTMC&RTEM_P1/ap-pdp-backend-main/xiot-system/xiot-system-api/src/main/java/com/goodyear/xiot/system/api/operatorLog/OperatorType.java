package com.goodyear.xiot.system.api.operatorLog;

public enum OperatorType {
    /**
     * 系统管理
     */
    SYSTEM,

    /**
     * 登录登出
     */
    LOGIN_LOGOUT,
    /**
     * 数据配置
     */
    DATA_CONFIGURATION,
    /**
     * 报警配置
     */
    ALARM_CONFIGURATION,
    /**
     * 报警处置
     */
    ALARM_HANDLING,
    /**
     * 手动取消报警
     */
    MANUALLY_CANCEL_THE_ALARM,
    /**
     * 其他
     */
    OTHER
}
