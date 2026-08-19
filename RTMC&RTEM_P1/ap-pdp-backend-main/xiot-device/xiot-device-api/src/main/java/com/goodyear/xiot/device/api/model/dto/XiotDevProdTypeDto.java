package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevProdTypeDto
 * @package: com.goodyear.xiot.device.api.model.dto
 * @author: fred
 * @date: 2021/12/22 13:54
 * 产品品类模型
 */
@Data
public class XiotDevProdTypeDto {

    private Long prodTypeId;
    private Long parentId;
    private String prodTypeName;
    private String prodTypeNo;
    private String remark;
}
