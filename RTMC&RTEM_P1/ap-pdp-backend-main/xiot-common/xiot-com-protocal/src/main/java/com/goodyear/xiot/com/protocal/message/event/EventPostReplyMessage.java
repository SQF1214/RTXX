package com.goodyear.xiot.com.protocal.message.event;

import com.goodyear.xiot.com.protocal.message.Message;

/**
 * 〈功能概述〉<br>
 *
 * @className: EventPostReplyMessage
 * @package: com.goodyear.xiot.com.protocal.message.event
 * @author: fred
 * @date: 2021/11/9 8:53
 */
public class EventPostReplyMessage extends Message {
    private String eventId;


    @Override
    public Type getType() {
        return Type.MODEL_EVENT_POST_REPLY;
    }
}
