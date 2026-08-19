package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/20 17:05
 **/
@Data
public class XiotDevOfflineReqVo {
    private String keyword;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
}
