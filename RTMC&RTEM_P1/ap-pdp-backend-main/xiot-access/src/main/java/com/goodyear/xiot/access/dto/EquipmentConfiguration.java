package com.goodyear.xiot.access.dto;


import lombok.Getter;
import lombok.Setter;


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

@Getter
@Setter
public class EquipmentConfiguration{



    /**
     * 主键ID
     */

    private Integer id;

    /**
     * SAP设备功能位置
     */

    private String sapFunctionalLocation;

    /**
     * 子部件ID
     */

    private String subPartId;

    /**
     * 子部件名称
     */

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
     * 创建时间
     */

    private LocalDateTime createTime;

    /**
     * 更新时间
     */

    private LocalDateTime updateTime;



}
