package com.goodyear.xiot.device.srv.base.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Date;
import java.util.Map;

@Getter
@AllArgsConstructor
public class TimeSeriesData{
    public static TimeSeriesData of(Date date, Map<String, Object> data) {
        return of(date == null ? System.currentTimeMillis() : date.getTime(), data);
    }

    public static TimeSeriesData of(long timestamp, Map<String, Object> data) {
        return new TimeSeriesData(timestamp, data);
    }

    private long timestamp;

    private Map<String,Object> data;




}
