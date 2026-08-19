package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/25 17:22
 **/
@Data
public class XiotAverageDto {
    private Long tenantId;
    private String devNo;
    private String sign;
    private Double avgValue;
}
