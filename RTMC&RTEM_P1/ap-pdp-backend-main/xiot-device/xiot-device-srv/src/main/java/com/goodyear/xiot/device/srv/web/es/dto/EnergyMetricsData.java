package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

@Data
public class EnergyMetricsData {
    private Integer totalBatches; // 总锅数
    private Double maxEnergyConsumption; // 最大能耗
    private Double minEnergyConsumption; // 最小能耗
    private Double avgEnergyConsumption; // 平均能耗
    private Double energyVarianceTimesTwo; // energy的方差乘2
}