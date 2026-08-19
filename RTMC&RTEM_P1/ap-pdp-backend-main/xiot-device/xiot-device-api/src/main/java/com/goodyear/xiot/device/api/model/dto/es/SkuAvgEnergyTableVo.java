package com.goodyear.xiot.device.api.model.dto.es;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;


@Getter
@Setter
public class SkuAvgEnergyTableVo {
    private static final long serialVersionUID = 1L;
    private Integer id;

    private String sku;
    /**
     * energy 字段对应 DECIMAL 类型，在 Java 中使用 BigDecimal 类型，
     * 确保精确度，避免浮点数运算的精度问题。
     */
    private BigDecimal energy;

    private String mark;
    private LocalDate startDate;
    private LocalDate endDate;
}
