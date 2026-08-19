package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;
import java.util.List;

@Data
public class SkuAggregatedEnergyResult {
    private EnergyMetricsData overallMetrics; // 整体指标数据 (Max, Min, Avg)
    private List<AggregatedBarChartData> barChartData; // 柱状图数据 (按年/月/日平均)
}