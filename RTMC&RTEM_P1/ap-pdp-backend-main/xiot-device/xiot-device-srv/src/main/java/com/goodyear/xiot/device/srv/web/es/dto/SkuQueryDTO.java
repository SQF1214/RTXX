package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;

import java.util.Date;

@Data
public class SkuQueryDTO {
    private Date startTime;
    private Date endTime;
    private String compoundName; // SKU
    private String batchNum; // 序号
    private Integer mixerPower;
    private Double dischargeTime;
    private Double chargeTime;
    private Integer compoundRev;
    private Integer pageNumber = 1;
    private Integer pageSize = 10;
    private String type; // 新增字段：用于时间维度聚合，例如 "year" (年), "month" (月), "day" (日)
}



