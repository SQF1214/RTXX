package com.goodyear.xiot.com.protocal.channel;

/**
 * 〈功能概述〉<br>
 *  channel 定义 kafka 通道中的topic
 * @className: Channels
 * @package: com.goodyear.xiot.com.protocal.channel
 * @author: fred
 * @date: 2021/11/9 8:34
 */
public interface Channels {

    /**
     * 设备属性上报topic 添加了componentId
     */
     String PROPERTY_POST_CHANNEL            = "property-post-send";
     String PROPERTY_POST_REPLY_CHANNEL      = "property-post-reply";
    /**
     * 设备属性反控发送topic
     */
    String PROPERTY_SET_CHANNEL             = "property-set-send";
    /**
     * 设备属性反控应答topic 添加了componentId
     */
     String PROPERTY_SET_REPLY_CHANNEL       = "property-set-reply";
    /**
     * 设备事件上报topic 添加了componentId
     */
    String EVENT_POST_CHANNEL               = "event-post-send";
    String EVENT_POST_REPLY_CHANNEL         = "event-post-reply";
    /**
     * 设备服务调用topic
     */
    String SERVICE_CALL_CHANNEL             = "service-call-send";
    /**
     * 设备服务调用返回topic 添加了componentId
     */
    String SERVICE_CALL_REPLY_CHANNEL       = "service-call-reply";

    /**
     * 告警-siddhi引擎订阅的topic
     */
    String ALARM_SIDDHI_INPUT_CHANNEL       = "alarm-siddhi-input";
    /**
     * 告警-siddhi引擎输出的topic
     */
    String ALARM_SIDDHI_OUTPUT_CHANNEL      = "alarm-siddhi-output";
}
