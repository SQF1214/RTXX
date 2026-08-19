package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.goodyear.xiot.device.api.serializer.LongJsonDeserializer;
import com.goodyear.xiot.device.api.serializer.LongJsonSerializer;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.api.serializer.LongJsonDeserializer;
import com.goodyear.xiot.device.api.serializer.LongJsonSerializer;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevProdModelVo
 * @package: com.goodyear.xiot.device.api.model.vo
 * @author: fred
 * @date: 2021/12/10 8:08
 */
@Data
public class XiotDevProdModelVo {
    @JsonSerialize(using = LongJsonSerializer.class)
    @JsonDeserialize(using = LongJsonDeserializer.class)
    @NotNull(message = "主键不能为空", groups = UpdateValidate.class)
    private Long id;

    @NotNull(message = "产品ID不能为空", groups = InsertValidate.class)
    private Long prodId;

    @NotBlank(message = "物模型不能为空", groups = InsertValidate.class)
    private String prodModel;

    private String verNo;

    private String verRemark;

}
