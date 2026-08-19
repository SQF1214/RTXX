package com.goodyear.xiot.com.protocal.channel.kafka;

import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.com.protocal.message.event.EventPostReplyMessage;
import com.goodyear.xiot.com.protocal.channel.ChannelProducer;
import com.goodyear.xiot.com.protocal.channel.Channels;
import com.goodyear.xiot.com.protocal.message.event.EventPostMessage;
import com.goodyear.xiot.com.protocal.message.event.EventPostReplyMessage;
import com.goodyear.xiot.com.protocal.message.property.PropertyPostMessage;
import com.goodyear.xiot.com.protocal.message.property.PropertyPostReplyMessage;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;


/**
 * 〈功能概述〉<br>
 *  备注：kafkaprodcuer暂不考虑多线程
 * @className: KafkaProducer
 * @package: com.goodyear.xiot.com.protocal.channel.kafka
 * @author: fred
 * @date: 2021/11/9 11:05
 */
@Component
public class KafkaChannelProducer extends ChannelProducer {

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;
    @Value("${component.id}")
    private String componentId;
    @Override
    public PropertyPostReplyMessage doSendPropertyPostMsg(PropertyPostMessage propertyPostMessage) {
        PropertyPostReplyMessage replyMessage = new PropertyPostReplyMessage();
        BeanUtils.copyProperties(propertyPostMessage, replyMessage);
        kafkaTemplate.send(Channels.PROPERTY_POST_CHANNEL+componentId, JSON.toJSONString(propertyPostMessage));
        return replyMessage;
    }

    @Override
    public EventPostReplyMessage doSendEventPostMsg(EventPostMessage eventPostMessage) {
        EventPostReplyMessage replyMessage = new EventPostReplyMessage();
        BeanUtils.copyProperties(eventPostMessage, replyMessage);
        kafkaTemplate.send(Channels.EVENT_POST_CHANNEL+componentId, JSON.toJSONString(eventPostMessage));
        return replyMessage;
    }
}
