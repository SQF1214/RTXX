package com.goodyear.xiot.alarm.api.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author : guoyong.zheng
 * @date : 2025-09-03
 * @description :
 **/
@Data
public class PmSettingVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String startDate;
    private String endDate;

}
