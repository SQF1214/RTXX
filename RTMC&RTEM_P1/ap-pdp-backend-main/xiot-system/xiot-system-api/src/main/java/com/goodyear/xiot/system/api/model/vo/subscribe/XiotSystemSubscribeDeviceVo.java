package com.goodyear.xiot.system.api.model.vo.subscribe;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * <p>
 * 
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
@Data
public class XiotSystemSubscribeDeviceVo {

    private Long id;

    /**
     * 订阅id
     */
    @ApiModelProperty(value=" 订阅id",required=true)
    @NotNull
    private Long subscribeId;

    /**
     * 设备id
     */
    @ApiModelProperty(value=" 设备id",required=true)
    @NotNull
    private Long devId;

    private String devName;

    private Long tenant_id;
}
