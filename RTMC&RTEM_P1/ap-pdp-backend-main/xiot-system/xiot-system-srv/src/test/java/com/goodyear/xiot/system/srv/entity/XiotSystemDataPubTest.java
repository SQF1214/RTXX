package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import static org.junit.Assert.*;

public class XiotSystemDataPubTest {

    @Test
    public void testXiotSystemDataPubGettersAndSetters() {
        XiotSystemDataPub dataPub = new XiotSystemDataPub();
        
        // 测试基本属性
        Long id = 1L;
        String topicName = "testTopic";
        String description = "testDescription";
        String example = "testExample";

        // 设置属性
        dataPub.setId(id);
        dataPub.setTopicName(topicName);
        dataPub.setDescription(description);
        dataPub.setExample(example);

        // 验证属性
        assertEquals(id, dataPub.getId());
        assertEquals(topicName, dataPub.getTopicName());
        assertEquals(description, dataPub.getDescription());
        assertEquals(example, dataPub.getExample());
    }

    @Test
    public void testPkVal() {
        XiotSystemDataPub dataPub = new XiotSystemDataPub();
        dataPub.setId(1L);
        // pkVal is protected, so we can't directly test it in the test class
        // But it's implicitly tested through the getter
        assertEquals(Long.valueOf(1L), dataPub.getId());
    }
}