package com.goodyear.xiot.access.dto;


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

@Getter
@Setter
public class SensorConfiguration  {

    private static final long serialVersionUID = 1L;

    /**
     * 自增主键ID
     */

    private Integer id;

    /**
     * 传感器ID，如P-E-3-PH-1
     */

    private String sensorId;

    /**
     * 传感器名称，如PH1
     */

    private String sensorName;

    /**
     * 传感器类型，如PH
     */

    private String sensorType;

    /**
     * SAP设备功能位置，如MIX3#
     */

    private String sapFunctionalLocation;

    /**
     * 子部件ID，如10000000000000525
     */

    private String subPartId;


    private String subPartName;

    /**
     * 记录创建时间
     */

    private LocalDateTime createTime;

    /**
     * 记录更新时间
     */

    private LocalDateTime updateTime;

}
