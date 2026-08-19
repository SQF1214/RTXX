package com.goodyear.xiot.device.srv.store.job;

import lombok.Data;

@Data
public class TimeData {
    private String deviceNo;
    private String devAccessMode;
    private String key;
    private String status;
    private Long heart;
    private Long id;
    private Long tenantId;
    private String prodNo;
}
