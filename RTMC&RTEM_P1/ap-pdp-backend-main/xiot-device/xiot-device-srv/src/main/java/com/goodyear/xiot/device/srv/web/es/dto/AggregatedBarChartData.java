package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

@Data
public class AggregatedBarChartData {
    // 时间单位，例如 "2025-W31" (周), "2025-07" (月), "2025-07-25" (日), "2025" (年)
    private String timeUnit;
    private Long batchNums;
    private Double averageEnergy; // 该时间单位下的平均能耗
}