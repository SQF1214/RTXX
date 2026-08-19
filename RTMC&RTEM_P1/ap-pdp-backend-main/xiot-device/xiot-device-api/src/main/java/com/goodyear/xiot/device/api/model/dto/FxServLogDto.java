package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/28 13:41
 * 开启防汛前每个设备保存的周期信息
 **/
@Data
public class FxServLogDto {
    private String devNo;
    private String devAccessMode;
    private String prodNo;
    private Long tenantId;
    private Integer rtdInterval;
    private Integer sendRtdInterval;
    private Long heart;

}
