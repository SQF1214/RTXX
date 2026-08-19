package com.goodyear.xiot.device.api.model.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class EquipmentConfigurationDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * SAP设备功能位置
     */
    @NotBlank
    private String sapFunctionalLocation;

    /**
     * 子部件ID
     */
    @NotBlank
    private String subPartId;

    /**
     * 子部件名称
     */
    @NotBlank
    private String subPartName;

    /**
     * 工厂
     */
    private String plant;

    /**
     * 生产单元
     */
    private String mu;

    /**
     * 区域
     */
    private String area;

    /**
     * 设备名称
     */
    private String equipmentName;

    /**
     * 部件名称
     */
    private String equipmentPartName;

    /**
     * 图片地址
     */
    private String pictureUrl;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
