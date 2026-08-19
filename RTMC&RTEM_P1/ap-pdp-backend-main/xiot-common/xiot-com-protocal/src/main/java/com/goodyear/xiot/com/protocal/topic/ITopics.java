package com.goodyear.xiot.com.protocal.topic;

/**
 * 〈功能概述〉<br>
 *
 * @interfacename: ITopics
 * @package: com.goodyear.xiot.com.protocal.topic
 * @author: fred
 * @date: 2021/11/9 7:49
 */
public interface ITopics {

    String BASE_PREFIX = "/api/v1/";

    String PRODUCT_WCC = "{productNo}"; // 物模型Topic中产品编号替换符
    String DEVICE_WCC  = "{deviceNo}";  // 物模型Topic中设备编号替换符
    String EVENT_WCC   = "{eventId}";   // 物模型Topic中事件编号替换符
    String SERVICE_WCC = "{serviceId}"; // 物模型Topic中服务编号替换符

}
