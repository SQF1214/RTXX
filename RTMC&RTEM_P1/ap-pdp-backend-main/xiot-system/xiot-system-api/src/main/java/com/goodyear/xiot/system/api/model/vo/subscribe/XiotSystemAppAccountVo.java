package com.goodyear.xiot.system.api.model.vo.subscribe;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * <p>
 * 应用平台账号信息。订阅用
 * </p>
 *
 * @author goodyear
 * @since 2020-08-28
 */
@Data
public class XiotSystemAppAccountVo {

    private Long id;

    private Long appId;
    /**
     * 平台
     */
    @ApiModelProperty(value=" 平台",required=false)
    private String platform;

    /**
     * 账号信息json
     */
    @ApiModelProperty(value=" 账号信息json",required=false)
    private String accountinfo;



}
