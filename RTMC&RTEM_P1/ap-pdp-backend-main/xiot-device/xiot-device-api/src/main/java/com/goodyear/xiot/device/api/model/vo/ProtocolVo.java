package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDate;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/10/27 13:45
 **/
@Data
public class ProtocolVo {

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "协议名称")
    private String name;

    @ApiModelProperty(value = "接收端口")
    private String url;

    @ApiModelProperty(value = "创建日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate createDate;

    @ApiModelProperty(value = "接入方式")
    private String mode;

    private String username;

    private Long deviceSum;

    private Long createBy;


}
