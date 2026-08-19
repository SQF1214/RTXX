package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/15 15:09
 **/
@Data
public class DeviceServiceVo {
    private String traceId;
    private String devName;
    private String devNo;
    private String prodNo;
    private Long tenantId;
    private String password;
    private String prodName;
    private String taskType;
    private String devAccessMode;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    private String username;
    private Integer type;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime completeTime;
    private LocalDate start;
    private LocalDate end;
    private Boolean isStartfx;
    private Boolean isTiming;
    private Long heart;
    private String status;
    private Long createBy;
}
