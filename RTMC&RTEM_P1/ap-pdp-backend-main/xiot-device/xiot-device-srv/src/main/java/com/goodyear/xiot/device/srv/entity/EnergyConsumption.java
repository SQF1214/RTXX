package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * <p>
 * 能耗预计设置表
 */
@TableName("energy_consumption")
@Getter
@Setter
public class EnergyConsumption extends Model<EnergyConsumption> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "能耗预计设置表id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "类型，1：电能，2：蒸汽，3、压缩空气")
    private String type;

    @ApiModelProperty(value = "预计能耗")
    private Double consumption;

    @ApiModelProperty(value = "预计能耗系数")
    private Double coefficient;


    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
