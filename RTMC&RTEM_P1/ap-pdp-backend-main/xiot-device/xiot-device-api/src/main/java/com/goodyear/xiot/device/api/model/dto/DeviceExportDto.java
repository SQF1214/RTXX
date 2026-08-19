package com.goodyear.xiot.device.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/29 16:39
 **/
@Data
public class DeviceExportDto {
    //序号字段
    @JsonIgnore
    private Integer id;
    private String devNo;
    private String devName;
    private String posId;
    private String posName;
    private String nodeId;
    private String nodeCode;
    @JsonIgnore
    private LocalDateTime loginTime;
    private String systemtype;
    private String wsLvel1;
    private String wsLvel2;
    private String wsLvel3;
    private String streetName;
    private String description;
    private String road;
    private String prodName;
    private String prodNo;
    private String prodTypeName;
    private Float y0000h;
    private Float y0000z;
    @JsonIgnore
    private String jcyzList;
    private String monitorObj;
    private String monitorIndex;
    private Double posX;
    private Double posY;
    private Double lon;
    private Double lat;
    private String deviceCompany;
    private LocalDate buyDate;
    private String belongDept;
    private String operationDept;
    private LocalDateTime createTime;
    private Long createBy;
    private String username;
    private String deviceSeries;
    private String deviceModel;
    private LocalDate exFactoryDate;
    private String deviceIccid;
    private String deviceOnState;
    private Integer frequency;
    private String reportDept;
    private LocalDate reportDate;
    private String deviceMonitorState;
    private String isEnabled;
    private String assetCode;
    private String isLj;
    private String simNum;
    private String operator;

}
