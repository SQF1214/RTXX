package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

@Data
public class LineChartData {
    private String batchNum;                    // 批次号（横坐标）
    private String compoundName;                    // 批次号（横坐标）
    private String time;                    // 批次号（横坐标）
    private Long runNum;                    // 批次号（横坐标）
    private Double chargeIdlePowerDuration;     // 上料空载功率时间差
    private Double dischargeIdlePowerDuration;  // 下料空载功率时间差

    // 新增字段
    private Double chargeIdlePowerAvg;
    private Double dischargeIdlePowerAvg;
}