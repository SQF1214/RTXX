package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/4/15 14:54
 **/
@Data
public class MqttUserVo  {

    private String username;

    private String password;

    private Boolean isSuperuser;

    private LocalDateTime created;
}
