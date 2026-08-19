package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;
import java.util.List;

@Data
public class SkuEnergyAnalysisResult {
    private List<EnergyLineChartData> lineChartData; // 折线类数据
    private EnergyMetricsData metricsData;           // 指标类数据
}