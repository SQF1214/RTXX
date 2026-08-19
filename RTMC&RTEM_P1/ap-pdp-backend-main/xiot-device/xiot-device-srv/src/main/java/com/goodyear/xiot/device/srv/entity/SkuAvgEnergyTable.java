package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@TableName("sku_avg_energy_table")
@Getter
@Setter
public class SkuAvgEnergyTable extends Model<SkuAvgEnergyTable> {
    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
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
