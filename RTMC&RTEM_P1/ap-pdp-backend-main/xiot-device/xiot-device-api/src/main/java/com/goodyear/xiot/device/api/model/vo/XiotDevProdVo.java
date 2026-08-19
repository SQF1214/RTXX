package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdTypeDto;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdTypeDto;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevProdVo
 * @package: com.goodyear.xiot.device.api.model.vo
 * @author: fred
 * @date: 2021/12/7 11:25
 */
@Data
public class XiotDevProdVo {

    @NotNull(message = "产品id不能为空", groups = UpdateValidate.class)
    private Long prodId;
    private Long tenantId;
    @NotNull(message = "产品类型不能为空", groups = InsertValidate.class)
    private Long prodTypeId;
    private String prodCompany;
    @NotNull(message = "产品名称不能为空", groups = InsertValidate.class)
    private String prodName;
    @NotNull(message = "产品编码不能为空", groups = InsertValidate.class)
    private String prodNo;
    @NotNull(message = "产品key不能为空", groups = InsertValidate.class)
    private String prodKey;
    private String iconPath;
    @NotNull(message = "节点类型不能为空", groups = InsertValidate.class)
    private Integer nodeType;
    @NotNull(message = "网络类型不能为空", groups = InsertValidate.class)
    private Integer networkType;
    private Integer verifyType;
    private String remark;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    private XiotDevProdTypeDto prodTypeInfo;
    //在指定标签下的产品
    private List<Long> tagId;

    private String storePolicy;
    //设备数量
    private Integer deviceNum;
    private Long heart;
    private Long protocolId;




}
