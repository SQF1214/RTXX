package com.goodyear.xiot.device.srv.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ServiceLogUtilTest {

    @Test
    void testGetMessageId() {
        // 测试getMessageId方法返回非空字符串
        String messageId1 = ServiceLogUtil.getMessageId();
        String messageId2 = ServiceLogUtil.getMessageId();
        
        assertNotNull(messageId1);
        assertNotNull(messageId2);
        assertNotEquals(messageId1, messageId2); // 雪花算法应该生成不同的ID
        assertTrue(messageId1.matches("\\d+")); // 雪花算法生成的应该是数字字符串
    }
}