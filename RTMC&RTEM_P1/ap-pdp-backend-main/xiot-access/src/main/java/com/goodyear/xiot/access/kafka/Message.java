package com.goodyear.xiot.access.kafka;

import lombok.Data;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.TimeZone;

/**
 * 〈功能概述〉<br>
 *  消息基类，继承该类的消息定义两方面数据：
 *  1、外部设备或网关向平台发送数据
 *  2、平台网关插件解析后进入kafka channel中的数据
 * @className: Message
 * @package: com.goodyear.xiot.com.protocal.message
 * @author: fred
 * @date: 2021/11/9 7:50
 */
@Data
public abstract class Message implements Serializable {

    //预留消息Type
    public enum Type {
        MODEL_PROPERTY_POST          (1),
        MODEL_PROPERTY_POST_REPLY    (2),
        MODEL_PROPERTY_SET           (3),
        MODEL_PROPERTY_SET_REPLY     (4),
        MODEL_EVENT_POST             (5),
        MODEL_EVENT_POST_REPLY       (6),
        MODEL_SERVICE_CALL           (7),
        MODEL_SERVICE_CALL_REPLY     (8),
        MODEL_STATE_UPDATE           (9);

        final private int val;

        Type(int val) {
            this.val = val;
        }

        static Type valueOf(int i) {
            for(Type t: Type.values()) {
                if (t.val == i) {
                    return t;
                }
            }
            return null;
        }
    }

    private String tenantId;  //租户ID
    private String messageId; //消息ID，设备主动上报消息该字段允许为空
    private String productNo; //产品编号
    private String deviceNo;  //设备编号

    //Long timestamp = System.currentTimeMillis(); //时间戳，默认为系统当前时间
     Long  timestamp; //时间戳，默认为系统当前时间
    public abstract Type getType();
    //String timestamp ;


}
