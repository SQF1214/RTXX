package com.goodyear.xiot.access.dto;

import lombok.Data;

import java.math.BigDecimal;
@Data
public class PlcData {
    private Long timestamp;
    private Double stockTempLaydown;
    private Double stockTempTakeaway;
}
