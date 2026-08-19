package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/1/3 16:59
 **/
@Data
public class PosTransReqVo {
    private String devNo;
    private Long prodId;
    private String keyword;
    private LocalDate startTime;
    private LocalDate endTime;


}
