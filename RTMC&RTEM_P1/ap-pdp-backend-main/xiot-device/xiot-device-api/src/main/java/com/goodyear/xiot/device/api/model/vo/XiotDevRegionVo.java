package com.goodyear.xiot.device.api.model.vo;

import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevRegionVo
 * @package: com.goodyear.xiot.device.api.model.vo
 * @author: fred
 * @date: 2021/11/16 14:41
 */
@Data
public class XiotDevRegionVo {
    @NotNull(message = "主键不能为空", groups = UpdateValidate.class)
    private Long regionId;
    @NotNull(message = "省份参数缺失", groups = InsertValidate.class)
    private String province;
    @NotNull(message = "城市参数缺失", groups = InsertValidate.class)
    private String city;
    private String district;
    @NotNull(message = "街道参数缺失", groups = InsertValidate.class)
    private String street;
    private String community;
    @NotNull(message = "坐标参数缺失", groups = InsertValidate.class)
    private String mapCenter;
    @NotNull(message = "区域名称参数缺失", groups = InsertValidate.class)
    private String regionName;

}
