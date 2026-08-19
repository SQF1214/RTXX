package com.goodyear.xiot.device.srv.store.job;

import lombok.Data;

import java.util.Objects;
@Data
public class SkuProcessedDataDTO {
    private String sku;
    private String potNumber;
    private Double chargeTime;
    private Double dischargeTime;
    private Double chargeIdle;
    private Double dischargeIdle;
    private Double energy;
    private Long timestamp;
    private Long runNum;
    // 新增字段
    private Double chargeIdlePowerAvg;
    private Double dischargeIdlePowerAvg;

    public SkuProcessedDataDTO() {
    }

    public SkuProcessedDataDTO(String sku, String potNumber, Double chargeTime, Double dischargeTime,
                               Double chargeIdle, Double dischargeIdle, Long timestamp,
                               Double chargeIdlePowerAvg, Double dischargeIdlePowerAvg) {
        this.sku = sku;
        this.potNumber = potNumber;
        this.chargeTime = chargeTime;
        this.dischargeTime = dischargeTime;
        this.chargeIdle = chargeIdle;
        this.dischargeIdle = dischargeIdle;
        this.timestamp = timestamp;
        this.chargeIdlePowerAvg = chargeIdlePowerAvg;
        this.dischargeIdlePowerAvg = dischargeIdlePowerAvg;
    }

    // Getters and Setters
    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getPotNumber() {
        return potNumber;
    }

    public void setPotNumber(String potNumber) {
        this.potNumber = potNumber;
    }

    public Double getChargeTime() {
        return chargeTime;
    }

    public void setChargeTime(Double chargeTime) {
        this.chargeTime = chargeTime;
    }

    public Double getDischargeTime() {
        return dischargeTime;
    }

    public void setDischargeTime(Double dischargeTime) {
        this.dischargeTime = dischargeTime;
    }

    public Double getChargeIdle() {
        return chargeIdle;
    }

    public void setChargeIdle(Double chargeIdle) {
        this.chargeIdle = chargeIdle;
    }

    public Double getDischargeIdle() {
        return dischargeIdle;
    }

    public void setDischargeIdle(Double dischargeIdle) {
        this.dischargeIdle = dischargeIdle;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    // 新增 Getter 和 Setter
    public Double getChargeIdlePowerAvg() {
        return chargeIdlePowerAvg;
    }

    public void setChargeIdlePowerAvg(Double chargeIdlePowerAvg) {
        this.chargeIdlePowerAvg = chargeIdlePowerAvg;
    }

    public Double getDischargeIdlePowerAvg() {
        return dischargeIdlePowerAvg;
    }

    public void setDischargeIdlePowerAvg(Double dischargeIdlePowerAvg) {
        this.dischargeIdlePowerAvg = dischargeIdlePowerAvg;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SkuProcessedDataDTO that = (SkuProcessedDataDTO) o;
        return Objects.equals(sku, that.sku) &&
                Objects.equals(potNumber, that.potNumber) &&
                Objects.equals(chargeTime, that.chargeTime) &&
                Objects.equals(dischargeTime, that.dischargeTime) &&
                Objects.equals(chargeIdle, that.chargeIdle) &&
                Objects.equals(dischargeIdle, that.dischargeIdle) &&
                Objects.equals(timestamp, that.timestamp) &&
                Objects.equals(chargeIdlePowerAvg, that.chargeIdlePowerAvg) && // 新增
                Objects.equals(dischargeIdlePowerAvg, that.dischargeIdlePowerAvg); // 新增
    }

    @Override
    public int hashCode() {
        return Objects.hash(sku, potNumber, chargeTime, dischargeTime, chargeIdle, dischargeIdle, timestamp,
                chargeIdlePowerAvg, dischargeIdlePowerAvg); // 新增
    }

    @Override
    public String toString() {
        return "SkuProcessedDataDTO{" +
                "sku='" + sku + '\'' +
                ", potNumber='" + potNumber + '\'' +
                ", chargeTime=" + chargeTime +
                ", dischargeTime=" + dischargeTime +
                ", chargeIdle=" + chargeIdle +
                ", dischargeIdle=" + dischargeIdle +
                ", timestamp=" + timestamp +
                ", chargeIdlePowerAvg=" + chargeIdlePowerAvg + // 新增
                ", dischargeIdlePowerAvg=" + dischargeIdlePowerAvg + // 新增
                '}';
    }
}