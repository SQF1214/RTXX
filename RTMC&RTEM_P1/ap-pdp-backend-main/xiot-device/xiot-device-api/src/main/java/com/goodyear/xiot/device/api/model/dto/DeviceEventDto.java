package com.goodyear.xiot.device.api.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/18 11:11
 * 查询设备事件上报的属性值 模型
 **/
@Data
public class DeviceEventDto {
    @NotNull
    private String deviceNo;
    @NotNull
    private String prodNo;
    //0 自定义 1 1小时 2 24小时 3 7天
    private Integer timeType;
    //事件的sign
    private String eventSign;
    //事件类型，告警/提醒/故障
    private String eventType;
    //自定义的时候需要传startTime和endTime
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;


}
