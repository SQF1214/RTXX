package com.goodyear.xiot.access.kafka;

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
     String PROPERTY_POST_CHANNEL            = "property-send-goodyear";
    // String PROPERTY_POST_CHANNEL            = "property-post-send-goodPh";
}
