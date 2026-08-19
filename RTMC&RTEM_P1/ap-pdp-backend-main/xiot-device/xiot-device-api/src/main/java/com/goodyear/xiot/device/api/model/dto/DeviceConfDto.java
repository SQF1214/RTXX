package com.goodyear.xiot.device.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/7 9:35
 * 发送设备激活消息的实体
 **/
@Data
public class DeviceConfDto {
    private String devNo;
    private Boolean isEnable;
    private String prodNo;
    private String devAccessMode;
    private long tenantId;


}
