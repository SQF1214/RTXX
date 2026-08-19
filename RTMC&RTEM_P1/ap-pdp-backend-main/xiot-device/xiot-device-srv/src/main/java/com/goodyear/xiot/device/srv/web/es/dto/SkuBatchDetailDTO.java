package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

import java.util.Date;

@Data
public class SkuBatchDetailDTO {
    private String compoundName; // SKU
    private String batchNum; // 序号 横坐标锅
    private Integer mixerPower;
    private Double dischargeTime;
    private Double batchEnergy;
    private Double chargeTime;
    private Integer compoundRev;
    private Date dateTime; // DateTime
    private Long timestamp; // DateTime
    private Long runNum; // DateTime

    // 新增字段
    private Double chargeIdlePowerAvg;
    private Double dischargeIdlePowerAvg;
}