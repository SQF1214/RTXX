package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/28 17:09
 **/
@Data
public class XiotDevServiceLogHeartDto {
    private String traceId;

    private Long tenantId;

    private String serviceSign;

    private String inputData;

    private String outputData;

    private Integer type;

    private String devNo;

    private String prodNo;

    private Integer srvType;

    private Long createBy;

    private LocalDateTime createTime;

    private LocalDateTime completeTime;

    private String remark;
    private Long heart;
}
