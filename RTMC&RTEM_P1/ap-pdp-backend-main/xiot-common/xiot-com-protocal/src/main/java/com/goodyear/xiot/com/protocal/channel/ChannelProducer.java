package com.goodyear.xiot.com.protocal.channel;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.event.EventPostReplyMessage;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.event.EventPostMessage;
import com.goodyear.xiot.com.protocal.message.event.EventPostReplyMessage;
import com.goodyear.xiot.com.protocal.message.property.PropertyPostMessage;
import com.goodyear.xiot.com.protocal.message.property.PropertyPostReplyMessage;

/**
 * 〈功能概述〉<br>
 *  非RPC类调用接口
 * @interfacename: IChannelProducer
 * @package: com.goodyear.xiot.com.protocal.channel
 * @author: fred
 * @date: 2021/11/9 11:03
 */
public abstract class ChannelProducer {

    public Message doSendMsg(Message message){
        if(message instanceof PropertyPostMessage){
            return doSendPropertyPostMsg((PropertyPostMessage)message);
        }else if(message instanceof  EventPostMessage){
            return doSendEventPostMsg((EventPostMessage)message);
        }
        return null;
    }

    public abstract PropertyPostReplyMessage doSendPropertyPostMsg(PropertyPostMessage propertyPostMessage);
    public abstract EventPostReplyMessage doSendEventPostMsg(EventPostMessage eventPostMessage);


}
