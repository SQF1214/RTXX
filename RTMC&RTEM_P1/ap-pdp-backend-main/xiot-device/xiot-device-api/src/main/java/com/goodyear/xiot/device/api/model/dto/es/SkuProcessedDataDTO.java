package com.goodyear.xiot.device.api.model.dto.es;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Objects;

@Data
public class SkuProcessedDataDTO {
    private String sku;
    private String potNumber;
    private Double chargeTime;
    private Double dischargeTime;
    private Double chargeIdle;
    private Double dischargeIdle;
    private BigDecimal energy;
    private Long timestamp;
    private Long runNum;
    private Double chargeIdlePowerAvg;
    private Double dischargeIdlePowerAvg;
}