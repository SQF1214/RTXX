package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/16 10:13
 **/
@Data
public class DeviceServiceLogDetailVo {
    private String traceId;
    private String devName;
    private String devNo;
    private String taskType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    private Integer type;
    private String ins;
    private String outputData;
    private String remark;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime completeTime;
    private String status;
    private String srvType;

}
