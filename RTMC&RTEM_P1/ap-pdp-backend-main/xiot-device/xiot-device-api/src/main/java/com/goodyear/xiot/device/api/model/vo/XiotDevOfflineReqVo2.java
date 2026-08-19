package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/20 17:05
 **/
@Data
public class XiotDevOfflineReqVo2 {
    private String keyword;
    private LocalDate startDate;
    private LocalDate endDate;
}
