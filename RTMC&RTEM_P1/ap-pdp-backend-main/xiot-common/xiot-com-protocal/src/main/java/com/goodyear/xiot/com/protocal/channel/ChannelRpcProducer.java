package com.goodyear.xiot.com.protocal.channel;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallMessage;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallReplyMessage;

/**
 * 〈功能概述〉<br>
 *  RPC类调用接口实现
 * @interfacename: IChannelRpcProducer
 * @package: com.goodyear.xiot.com.protocal.channel
 * @author: fred
 * @date: 2021/11/9 11:03
 */
public abstract class ChannelRpcProducer {

    public static Long CALL_TIME_THRESHOLD = 20l; //rpc 调用最大阈值时间，超过20秒全部丢弃

    public Message doRPCCall(Message message, Long timeout){

        if(message instanceof ServiceCallMessage){
            timeout = (timeout != null?timeout:CALL_TIME_THRESHOLD);
            return doServiceRpcCall((ServiceCallMessage)message, timeout);
        }

        return null;
    }

    public abstract ServiceCallReplyMessage doServiceRpcCall(ServiceCallMessage message, Long timeout);


}
