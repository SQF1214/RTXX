package com.goodyear.xiot.device.api.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevProdDto
 * @package: com.goodyear.xiot.device.api.model.dto
 * @author: fred
 * @date: 2021/12/22 13:54
 * 数据库查询产品 返回模型
 */
@Data
public class XiotDevProdDto {

    private Long prodId;
    private Long tenantId;
    private Long prodTypeId;
    private String prodCompany;
    private String prodName;
    private String prodNo;
    private String prodKey;
    private String prodTypeName;
    private String prodTypeNo;
    private String iconPath;
    private Integer nodeType;
    private Integer networkType;
    private Integer verifyType;
    private String remark;
    private Long heart;
    private Long protocolId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone="GMT+8")
    private LocalDateTime createTime;
    private XiotDevProdTypeDto prodTypeInfo;

}
