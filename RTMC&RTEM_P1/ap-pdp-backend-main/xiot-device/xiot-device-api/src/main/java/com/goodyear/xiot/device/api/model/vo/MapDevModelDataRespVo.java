package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/2/17 10:59
 * 地址上设备物模型返回值
 **/
@Data
public class MapDevModelDataRespVo {
    /**
     * 物模型
     */
    private String metric;

    /**
     * 物模型类型，字符串，数值，枚举等
     */
    private String type;

    /**
     * sign name
     */
    private String itemName;

    /**
     * 最新值
     */
    private Object value1;
    /**
     * 最新值的时间
     */
    private Long timestamp1;
    /**
     * 倒数第二最新值
     */
    private Object value2;

    /**
     * 倒数第二最新值的时间
     */
    private Long timestamp2;

    private String unit;


}
