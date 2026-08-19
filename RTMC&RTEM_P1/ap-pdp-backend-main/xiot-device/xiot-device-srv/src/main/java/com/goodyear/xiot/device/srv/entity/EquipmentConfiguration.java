package com.goodyear.xiot.device.srv.entity;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.time.LocalDateTime;
/**
 * <p>
 * 设备配置信息表
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@TableName("equipment_configuration")
@Getter
@Setter
public class EquipmentConfiguration extends Model<EquipmentConfiguration> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @ExcelIgnore
    private Integer id;

    /**
     * SAP设备功能位置
     */
    @NotBlank
    @ExcelProperty("SAPFunctionalLocation")
    private String sapFunctionalLocation;

    /**
     * 子部件ID
     */
    @NotBlank
    @ExcelProperty("SubPartID")
    private String subPartId;

    /**
     * 子部件名称
     */
    @NotBlank
    @ExcelProperty("SubPartName")
    private String subPartName;

    /**
     * 工厂
     */
    @ExcelIgnore
    private String plant;

    /**
     * 生产单元
     */
    @ExcelIgnore
    private String mu;

    /**
     * 区域
     */
    @ExcelIgnore
    private String area;

    /**
     * 设备名称
     */
    @ExcelIgnore
    private String equipmentName;

    /**
     * 部件名称
     */
    @ExcelIgnore
    private String equipmentPartName;

    /**
     * 图片地址
     */
    @ExcelIgnore
    private String pictureUrl;

    /**
     * 创建时间
     */
    @ExcelIgnore
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @ExcelIgnore
    private LocalDateTime updateTime;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
