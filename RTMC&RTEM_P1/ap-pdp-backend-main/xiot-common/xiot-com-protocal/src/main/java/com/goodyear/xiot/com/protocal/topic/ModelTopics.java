package com.goodyear.xiot.com.protocal.topic;


import static com.goodyear.xiot.com.protocal.topic.ITopics.*;

/**
 * 〈功能概述〉
 * 定义对外开放的物模型Topic，包括：
 *      HTTP协议URL定义
 *      COAP协议URL定义
 *      MQTT协议双向TOPIC定义
 *
 * @className: Topics
 * @package: com.goodyear.xiot.com.protocal.topic
 * @author: fred
 * @date: 2021/11/9 8:08
 */
public class ModelTopics {

    private static final String MODEL_PREFIX = "sys/"; //物模型相关主题前缀



    /*---------------------------------------物模型 属性------------------------------------------------*/
    //【上行】属性上报
    public static final String PROPERTY_POST_TOPIC
            = ITopics.BASE_PREFIX + MODEL_PREFIX + ITopics.PRODUCT_WCC + "/" + ITopics.DEVICE_WCC + "/thing/property/post";
    //【下行】属性上报返回
    public static final String PROPERTY_POST_REPLY_TOPIC
            = ITopics.BASE_PREFIX + MODEL_PREFIX + ITopics.PRODUCT_WCC + "/" + ITopics.DEVICE_WCC + "/thing/property/post_reply";
    //【下行】属性设置
    public static final String PROPERTY_SET_TOPIC
            = ITopics.BASE_PREFIX + MODEL_PREFIX + ITopics.PRODUCT_WCC + "/" + ITopics.DEVICE_WCC + "/thing/property/set";
    //【上行】属性设置返回
    public static final String PROPERTY_SET_REPLY_TOPIC
            = ITopics.BASE_PREFIX + MODEL_PREFIX + ITopics.PRODUCT_WCC + "/" + ITopics.DEVICE_WCC + "/thing/property/set_reply";



    /*---------------------------------------物模型 事件------------------------------------------------*/
    //【上行】事件上报
    public static final String EVENT_POST_TOPIC
            = ITopics.BASE_PREFIX + MODEL_PREFIX + ITopics.PRODUCT_WCC + "/" + ITopics.DEVICE_WCC + "/thing/event/"+ ITopics.EVENT_WCC + "/post";
    //【下行】事件上报返回
    public static final String EVENT_POST_REPLY_TOPIC
            = ITopics.BASE_PREFIX + MODEL_PREFIX + ITopics.PRODUCT_WCC + "/" + ITopics.DEVICE_WCC + "/thing/event/"+ ITopics.EVENT_WCC + "/post_reply";


    /*---------------------------------------物模型 服务------------------------------------------------*/
    //【下行】服务调用
    public static final String SERVICE_CALL_TOPIC
            = ITopics.BASE_PREFIX + MODEL_PREFIX + ITopics.PRODUCT_WCC + "/" + ITopics.DEVICE_WCC + "/thing/service/call/" + ITopics.SERVICE_WCC;
    //【上行】服务调用返回
    public static final String SERVICE_CALL_REPLY_TOPIC
            = ITopics.BASE_PREFIX + MODEL_PREFIX + ITopics.PRODUCT_WCC + "/" + ITopics.DEVICE_WCC + "/thing/service/call_reply/" + ITopics.SERVICE_WCC;


    public static String getPropertyTopic(String template, String productNo, String deviceNo){
        return template.replace(ITopics.PRODUCT_WCC, productNo).replace(ITopics.DEVICE_WCC,deviceNo);
    }

    public static String getEventTopic(String template, String productNo, String deviceNo, String eventId){
        return template.replace(ITopics.PRODUCT_WCC, productNo)
                .replace(ITopics.DEVICE_WCC,deviceNo)
                .replace(ITopics.EVENT_WCC, eventId);
    }

    public static String getServiceTopic(String template, String productNo, String deviceNo, String serviceId){
        return template.replace(ITopics.PRODUCT_WCC, productNo)
                .replace(ITopics.DEVICE_WCC,deviceNo)
                .replace(ITopics.SERVICE_WCC, serviceId);
    }


}
