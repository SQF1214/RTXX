package com.goodyear.xiot.device.srv.base.constant;

import lombok.Getter;
import lombok.Setter;
import org.elasticsearch.search.aggregations.bucket.histogram.DateHistogramInterval;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/1/4 11:03
 **/
public enum HistoryEnum {
    REAL("real", "yyyy-MM-dd HH:mm", "设备监测实时报表", null),
    DAY("day", "yyyy-MM-dd HH:mm", "设备监测日平均报表", DateHistogramInterval.HOUR),
    MONTH("month", "yyyy-MM-dd", "设备监测月平均报表", DateHistogramInterval.DAY),
    YEAR("year", "yyyy-MM", "设备监测年平均报表", DateHistogramInterval.MONTH),
    ;
    /**
     * 类型
     */
    private String type;
    /**
     * 时间格式化
     */
    @Getter
    private String format;
    /**
     * 导出标题
     */
    @Getter
    private String title;

    /**
     * es查询中使用的字段
     */
    @Getter
    private DateHistogramInterval interval;

    HistoryEnum(String type, String format, String title, DateHistogramInterval interval) {
        this.type = type;
        this.format = format;
        this.title = title;
        this.interval = interval;
    }

    public static HistoryEnum getByType(String type) {
        for (HistoryEnum value : HistoryEnum.values()) {
            if (value.type.equals(type)) return value;
        }
        throw new IllegalArgumentException("type传入错误");
    }

}
