package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

@Data
public class TableData {
    private Integer totalBatches;               // 总锅数
    private Double avgSwitchTime;               // 平均切换时间
    private Double minSwitchTime;               // 切换时间最小值
    private Double maxSwitchTime;               // 切换时间最大值
    private Double avgChargeTime;               // 平均投料时间
    private Double avgDischargeTime;            // 平均换料时间
    private Double avgIdleTime;                 // 平均主电机空载时间
    private Double maxIdlePower;                // 平均主电机空载功率最大值
    private Double minIdlePower;                // 平均主电机空载功率最小值
    private Double meanPlus2StdDev;             // 2倍δ+均值
}
// 锅，平均最大最小能耗，2倍
// 同一个sku下所有锅的均值。 要分年月日三个类型
// 时间，平均值  锅  平均最大最小能耗 （按类型 本周最大最小平均）