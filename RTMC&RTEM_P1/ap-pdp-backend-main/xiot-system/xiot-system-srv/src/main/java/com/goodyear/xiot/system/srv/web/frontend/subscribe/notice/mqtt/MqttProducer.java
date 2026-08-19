package com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.mqtt;

import org.springframework.integration.annotation.MessagingGateway;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.handler.annotation.Header;

/**
 * 〈功能概述〉<br>
 *
 * @className: MqttProducer
 * @package: com.goodyear.access.plugin.mqtt.service
 * @author: fred
 * @date: 2021/11/20 17:18
 */
@MessagingGateway(defaultRequestChannel = "MqttOutputChannel")
public interface MqttProducer {
    // 定义重载方法，用于消息发送
    void sendToMqtt(String payload);
    // 指定topic进行消息发送
    void sendToMqtt(@Header(MqttHeaders.TOPIC) String topic, String payload);
    void sendToMqtt(@Header(MqttHeaders.TOPIC) String topic, @Header(MqttHeaders.QOS) int qos, String payload);
}
