package com.goodyear.xiot.device.api.model.dto.es;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * ES设备指标数据DTO
 * @author goodyear
 */
@Data
@Accessors(chain = true)
@NoArgsConstructor
public class SkuMetricData implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * SKU
     */
    private String sku;

    /**
     * 锅号
     */
    private String potNumber;

    /**
     * 能耗
     */
    private BigDecimal energy;

    /**
     * 时间戳
     */
    private Long timestamp;

    /**
     * 其他可能有用的字段，根据实际情况添加
     */
    private Double chargeTime;
    private Double dischargeTime;
    private Double chargeIdle;
    private Double dischargeIdle;
    private Long runNum;

    // 完整的构造函数
    public SkuMetricData(String sku, String potNumber, BigDecimal energy, Long timestamp,
                         Double chargeTime, Double dischargeTime, Double chargeIdle, Double dischargeIdle, Long runNum) {
        this.sku = sku;
        this.potNumber = potNumber;
        this.energy = energy;
        this.timestamp = timestamp;
        this.chargeTime = chargeTime;
        this.dischargeTime = dischargeTime;
        this.chargeIdle = chargeIdle;
        this.dischargeIdle = dischargeIdle;
        this.runNum = runNum;
    }
}