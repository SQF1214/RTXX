package com.goodyear.xiot.device.api.model.vo;

import com.goodyear.xiot.device.api.model.dto.XiotDevMapModelDto;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.model.dto.XiotDevMapModelDto;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @program: xiot_platform
 * @description:地图上添加，更新设备。
 * @author: hcy
 * @create: 2021-01-18 15:04
 */
@Data
public class XiotDevMapModelAddVo {
    @NotNull
    @Min(0)
    private Long devId;

    private String position;

    private String posRemark;
    /**
     * 区域Id
     */
    @NotNull(groups = {InsertValidate.class})
    private Long regionId;

    /**
     * 模型列表
     */
    private List<XiotDevMapModelDto> moduleList;

}
