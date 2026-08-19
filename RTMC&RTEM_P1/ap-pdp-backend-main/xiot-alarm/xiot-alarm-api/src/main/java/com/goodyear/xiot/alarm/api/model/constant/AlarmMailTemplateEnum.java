package com.goodyear.xiot.alarm.api.model.constant;

import lombok.Getter;

/**
 * @author TT
 */

@Getter
public enum AlarmMailTemplateEnum {
    CLOSE("alarm-close"),
    NEW_BASIC("alarm-new-basic"),
    RECOVERY("alarm-recovery"),
    UPGRADE("alarm-upgrade"),
    UPGRADE_LEVEL("alarm-upgrade-level"),
    REPEATED("alarm-repeated"),
    UPGRADE_RED_1H("alarm-upgrade-red-1h"),
    UPGRADE_RED_30MIN("alarm-upgrade-red-30min"),
    UPGRADE_YELLOW("alarm-upgrade-yellow");

    private final String template;

    AlarmMailTemplateEnum(String template) {
        this.template = template;
    }

}