package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/4 13:39
 * 区域查询返回模型
 **/
@Data
public class XiotDevRegionDto {
    private Long regionId;
    private String province;
    private String city;
    private String district;
    private String street;
    private String community;
    private String mapCenter;
    private String regionName;
}
