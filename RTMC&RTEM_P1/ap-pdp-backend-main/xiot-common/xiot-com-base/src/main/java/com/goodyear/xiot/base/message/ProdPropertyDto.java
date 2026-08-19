package com.goodyear.xiot.base.message;

import lombok.Data;
import lombok.ToString;

/**
 * @program: xiot_platform
 * @description:
 * @author: hcy
 * @create: 2021-04-06 11:17
 */
@Data
@ToString
public class ProdPropertyDto {
    private String metric;
    private String value;
    private Long timestamp;
    private String prodNo;
    private String devNo;
}