package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

import java.util.Date;

@Data
public class EnergyLineChartData {
    private String batchNum; // 锅号 (对应 SkuBatchDetailDTO 的 batchNum)
    private String sku; // 锅号 (对应 SkuBatchDetailDTO 的 batchNum)
    private String time; // 锅号 (对应 SkuBatchDetailDTO 的 batchNum)
    private Double energy; // 该锅号的能耗 (直接使用 SkuBatchDetailDTO 的 energy 字段)
    private Long runNum; // 该锅号的能耗 (直接使用 SkuBatchDetailDTO 的 energy 字段)
}