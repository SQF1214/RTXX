package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/17 14:20
 * 设备事件上报返回模型
 **/
@Data
public class DeviceEventVo {
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime time;
    private String deviceNo;
    private String eventName;
    private String eventSign;
    private String eventType;
    private List<EventVo> eventOutput = new ArrayList<>();

    @Data
    @AllArgsConstructor
    public static class EventVo {
        private String metric;
        private Object value;
    }


}
