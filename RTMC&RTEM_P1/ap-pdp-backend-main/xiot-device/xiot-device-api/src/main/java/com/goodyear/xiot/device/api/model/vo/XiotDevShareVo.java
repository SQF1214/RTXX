package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/20 17:11
 **/
@Data
public class XiotDevShareVo {
    private Long id;

    @ApiModelProperty(value = "接口名称")
    private String name;

    @ApiModelProperty(value = "请求方式")
    private String method;

    @ApiModelProperty(value = "请求路径")
    private String path;

    @ApiModelProperty(value = "详情")
    private String detail;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "是否开启加密激活")
    private Integer isSecret;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;
}
