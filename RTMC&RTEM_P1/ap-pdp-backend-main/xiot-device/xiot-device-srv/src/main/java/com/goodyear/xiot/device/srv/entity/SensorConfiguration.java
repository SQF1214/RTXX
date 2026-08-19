package com.goodyear.xiot.device.srv.entity;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;
/**
 * <p>
 * 传感器配置信息表
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@TableName("sensor_configuration")
@Getter
@Setter
public class SensorConfiguration extends Model<SensorConfiguration> {

    private static final long serialVersionUID = 1L;

    /**
     * 自增主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @ExcelIgnore
    private Integer id;

    /**
     * 传感器ID，如P-E-3-PH-1
     */
    @ExcelProperty("SensorID")
    private String sensorId;

    /**
     * 传感器名称，如PH1
     */
    @ExcelProperty("SensorName")
    private String sensorName;

    /**
     * 传感器类型，如PH
     */
    @ExcelProperty("SensorType")
    private String sensorType;

    /**
     * SAP设备功能位置，如MIX3#
     */
    @ExcelProperty("SAPFunctionalLocation")
    private String sapFunctionalLocation;

    /**
     * 子部件ID，如10000000000000525
     */
    @ExcelProperty("SubPartID")
    private String subPartId;

    @ExcelProperty("SubPartName")
    @TableField(exist = false)
    private String subPartName;
    /**
     * 传感器所属域，rtem或rtmc
     */
    @ExcelProperty("Belong")
    private String belong;
    /**
     * 传感器位置
     */
    @ExcelIgnore
    private String position;

    /**
     * 图片地址
     */
    @ExcelIgnore
    private String pictureUrl;

    /**
     * 记录创建时间
     */
    @ExcelIgnore
    private LocalDateTime createTime;

    /**
     * 记录更新时间
     */
    @ExcelIgnore
    private LocalDateTime updateTime;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
