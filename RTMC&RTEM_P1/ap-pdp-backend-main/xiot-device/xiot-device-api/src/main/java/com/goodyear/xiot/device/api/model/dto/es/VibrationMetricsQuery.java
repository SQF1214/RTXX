
package com.goodyear.xiot.device.api.model.dto.es;

import lombok.Data;

import java.util.Date;
@Data
public class VibrationMetricsQuery {

    private String deviceNo;
    private String productNo;
    private String channel;
    private Date fromTime;
    private Date toTime;
    private Integer from;
    private Integer size;
    private String orderBy; // 排序字段
    private String order;   // 排序方向: "asc" 或 "desc"
    public VibrationMetricsQuery() {}
}