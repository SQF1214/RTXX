package com.goodyear.xiot.device.api.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevProdModelDto
 * @package: com.goodyear.xiot.device.api.model.dto
 * @author: fred
 * @date: 2021/12/22 13:55
 * 产品物模型
 */
@Data
public class XiotDevProdModelDto {

    private Long id;
    private Long tenantId;
    private Long prodId;
    private String prodNo;
    private String prodModel;
    private String verNo;
    private String verRemark;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

}
