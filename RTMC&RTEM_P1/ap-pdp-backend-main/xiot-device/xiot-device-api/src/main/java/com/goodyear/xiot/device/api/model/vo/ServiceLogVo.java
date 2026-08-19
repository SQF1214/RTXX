package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/3/4 16:07
 **/
@Data
public class ServiceLogVo {
    private String traceId;
    private String serviceSign;
    private String inputParam;
    private String outputParam;
    private String inputData;
    private String response;
    private String type;
    private Long devId;
    @NotNull
    private String devNo;
    private Long prodId;
    private String prodNo;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone="GMT+8")
    private LocalDateTime createTime;
}
