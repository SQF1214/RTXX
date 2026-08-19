package com.goodyear.xiot.base.constant;

import com.goodyear.xiot.base.utils.StringUtil;

/**
 * date: 2020/11/25
 * author: Spike
 * description:
 */
public enum TimeSpan {
    SECONDS("s"),
    MINS("m"),
    HOURS("h"),
    DAYS("d"),
    MONTHS("mon"),
    YEARS("y")
    ;

    private final String unit;

    TimeSpan(String unit) {
        this.unit = unit;
    }


    public String getUnit() {
        return unit;
    }
    public static TimeSpan getTimeSpanByUnit(String unit){
        if (StringUtil.isEmpty(unit)){
            return null;
        }
        for (TimeSpan timeSpan : TimeSpan.values()) {
            if (unit.equals(timeSpan.getUnit())){
                return timeSpan;
            }
        }
        return null;
    }
}
