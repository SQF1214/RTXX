package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

@Data
public class BarChartData {
    private String batchNum;                    // 批次号（横坐标）
    private Double maxChargeTime;               // 上料时间（柱状图）
    private Double maxDischargeTime;            // 下料时间（柱状图）
    private String compoundName;                // SKU名称
    private String time;                // SKU名称
    private Long runNum;                // SKU名称
}
