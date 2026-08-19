package com.goodyear.xiot.alarm.api.model.constant;

/**
 * @author TT
 */

public enum AlarmMailGroupEnum {
    HPT, MU, PLANT, ALL;

    public String getGroupName() {
        return this.name();
    }
}