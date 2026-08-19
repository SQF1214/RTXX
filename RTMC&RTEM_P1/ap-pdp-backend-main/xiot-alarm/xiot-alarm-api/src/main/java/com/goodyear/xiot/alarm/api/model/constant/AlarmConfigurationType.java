package com.goodyear.xiot.alarm.api.model.constant;

import lombok.Getter;

/**
 * @author TT
 */

@Getter
public enum AlarmConfigurationType {
    single("011", "单值"),
    difference("021", "差值"),
    voltage("031", "电压三相不平衡"),
    current("032", "电流三相不平衡"),
    collection("041", "采集故障"),
    sku("061", "SKU"),
    vibration("071", "振动");

    private final String code;
    private final String description;

    AlarmConfigurationType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public static AlarmConfigurationType fromCode(String code) {
        for (AlarmConfigurationType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid operate code: " + code);
    }
}