package com.goodyear.xiot.device.api.model.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevDeviceDto
 * @package: com.goodyear.xiot.device.api.model.dto
 * @author: fred
 * @date: 2021/12/22 13:57
 * 设备数据库查询返回模型
 */
@Data
public class XiotDevDeviceDto {
    private Long id;
    private Long prodId;
    private Long gatewayId;
    private String devName;
    private String devNo;
    private String devKey;
    private String position;
    private String status;
    private String remark;
    private Boolean isEnabled;
    private LocalDateTime loginTime;
    private LocalDateTime createTime;
    private String posRemark;
    //关联产品信息
    private XiotDevProdDto prodInfo;
    //网关设备信息
    private XiotDevDeviceDto gatewayInfo;
    private Long heart;
    private String tenantId;
    private String posId;
    private String posName;
    private String nodeCode;
    private Double posX;
    private Double posY;
    private Double lon;
    private Double lat;
    private String monitorObj;
    /**
     * 珠基高程修正值
     */
    private Float y0000z;
    /**
     * 黄基高程修正值
     */
    private Float y0000h;
    private String road;
    private String systemtype;
    private String deviceSeries;
    private String deviceModel;
    private LocalDate exFactoryDate;
    private String deviceIccid;
    private String deviceMonitorState;
    private String deviceOnState;
    private Integer frequency;
    private String password;
    private LocalDate buyDate;
    private String belongDept;
    private String operationDept;
    private String reportDept;
    private LocalDate reportDate;
    private List<String> pictures;
    private String deviceCompany;
    private String username;
    private String assetCode;
    private Boolean isLj;
    private Long createBy;
    private String devAccessMode;
    private String simNum;
    private String operator;

}
