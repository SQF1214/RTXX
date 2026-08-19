package com.goodyear.xiot.device.api.model.vo;

import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2021/12/31 9:49
 **/
@Data
public class ProdAddVo {


    @NotNull(message = "主键不能为空", groups = UpdateValidate.class)
    private Long prodId;

    @NotNull(message = "产品类型不能为空", groups = InsertValidate.class)
    private Long prodTypeId;
    /**
     * 标准产品id
     */
    private Long stdProdId;
    @NotBlank(message = "产品名称不能为空", groups = InsertValidate.class)
    private String prodName;
    /**
     * 产品厂商
     */
    private String prodCompany;
    /**
     * 验证类型：0一型一密 1一机一密 2 无需认证
     */
    private Integer verifyType;

    /**
     * 加盐字符串
     */
    private String salt;

    @NotBlank(message = "产品编码不能为空", groups = InsertValidate.class)
    private String prodNo;

    private String prodKey;

    @NotNull(message = "节点类型不能为空", groups = InsertValidate.class)
    private Integer nodeType;

    @NotNull(message = "网络类型不能为空", groups = InsertValidate.class)
    private Integer networkType;

    private String iconPath;

    private String remark;

    private Long heart;

    private Long protocolId;

    @NotBlank(message = "存储策略不能为空", groups = InsertValidate.class)
    private String storePolicy = DeviceConstant.DEFAULT_STORE_POLICY;
}
