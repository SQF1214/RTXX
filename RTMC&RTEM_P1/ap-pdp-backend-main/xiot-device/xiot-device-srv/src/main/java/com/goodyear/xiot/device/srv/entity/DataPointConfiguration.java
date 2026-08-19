package com.goodyear.xiot.device.srv.entity;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;
/**
 * <p>
 * 采集点配置信息表
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@Getter
@Setter
@TableName("data_point_configuration")
public class DataPointConfiguration extends Model<DataPointConfiguration> {

    private static final long serialVersionUID = 1L;

    /**
     * 自增主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @ExcelIgnore
    private Integer id;

    /**
     * 采集点ID，如P-E-3-PH-1
     */
    @ExcelProperty("DataPointID")
    private String dataPointId;

    /**
     * 采集点类型，如PH
     */
    @ExcelProperty("DataPointType")
    private String dataPointType;

    /**
     * 传感器ID，如P-E-3-PH-1
     */
    @ExcelProperty("SensorID")
    private String sensorId;

    /**
     * 数据类型，如float
     */
    @ExcelProperty("DataType")
    private String dataType;

    /**
     * 单位，如PH
     */
    @ExcelProperty("Unit")
    private String unit;

    /**
     * 阈值范围，如1~12
     */
    @ExcelIgnore
    private String rangeValue;

    /**
     * 备注
     */
    @ExcelIgnore
    private String remark;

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
