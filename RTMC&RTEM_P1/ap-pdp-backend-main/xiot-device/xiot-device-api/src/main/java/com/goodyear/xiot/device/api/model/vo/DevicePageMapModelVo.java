package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/18 14:44
 **/
@Data
public class DevicePageMapModelVo {
    private Long id;
    private String posName;
    private String devName;
    private String prodName;
    private String devNo;
    private String prodNo;
    private Long status;
    private Long eventId;
    private String iconPath;
    private Long prodId;
    private Double posX;
    private Double posY;
    private Double lon;
    private Double lat;
}
