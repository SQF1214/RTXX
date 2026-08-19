package com.goodyear.xiot.device.api.model.dto;


import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.lang.NonNull;

import java.time.LocalDate;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/4 16:21
 * 设备导入模型
 **/
@Data
@NoArgsConstructor
public class XiotDeviceLineDto {
    @NonNull
    private String devNo;
    @NonNull
    private String devName;
    private Long prodId;
    private String posId;
    private String deviceModel;
    private String deviceSeries;
    private String belongDept;
    private String reportDept;
    private String operationDept;
    private LocalDate buyDate;
    private LocalDate reportDate;
    private LocalDate exFactoryDate;
    private String deviceCompany;
    private String password;
    private String deviceOnState;


}
