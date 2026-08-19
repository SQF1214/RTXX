package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevProdTypeVo
 * @package: com.goodyear.xiot.device.api.model.vo
 * @author: fred
 * @date: 2021/11/16 16:17
 */
@Data
public class XiotDevProdTypeVo {

    private Long prodTypeId;
    private Long parentId;
    private String prodTypeName;
    private String prodTypeNo;
    private String remark;
}
