package com.goodyear.xiot.alarm.api.model.constant;

import lombok.Getter;

/**
 * @author TT
 */

@Getter
public enum AlarmOperateType {
    CREATE(1, "报警产生"),
    CONFIRM(2, "报警确认"),
    HANDLE(3, "报警处置"),
    RECOVER(4, "报警恢复"),
    CLOSE(5, "报警关闭");

    private final int code;
    private final String description;

    AlarmOperateType(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public static AlarmOperateType fromCode(int code) {
        for (AlarmOperateType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid operate code: " + code);
    }
}