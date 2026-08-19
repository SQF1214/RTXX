package com.goodyear.com.protocal.test;

import com.goodyear.xiot.com.protocal.topic.ModelTopics;

/**
 * 〈功能概述〉<br>
 *
 * @className: TopicTest
 * @package: com.goodyear.com.protocal.test
 * @author: fred
 * @date: 2021/11/9 9:07
 */
public class TopicTest {

    //临时测试，不增加Junit依赖


    public static void main(String[] args) {

        System.out.println(ModelTopics.
                getPropertyTopic(ModelTopics.PROPERTY_POST_TOPIC, "prod1", "dev01"));

        System.out.println(ModelTopics.
                getEventTopic(ModelTopics.EVENT_POST_TOPIC, "prod1", "dev01", "event01"));

        System.out.println(ModelTopics.
                getServiceTopic(ModelTopics.SERVICE_CALL_TOPIC, "prod1", "dev01", "srv01"));

    }
}
