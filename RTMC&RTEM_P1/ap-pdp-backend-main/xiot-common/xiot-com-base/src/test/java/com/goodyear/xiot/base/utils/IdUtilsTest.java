package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IdUtilsTest {

    @Test
    void testGetUuId() {
        String uuid1 = IdUtils.getUuId();
        String uuid2 = IdUtils.getUuId();
        
        assertNotNull(uuid1);
        assertNotNull(uuid2);
        assertNotEquals(uuid1, uuid2); // 确保生成的是不同的UUID
        assertEquals(32, uuid1.length()); // UUID去掉横线后应该是32个字符
        assertEquals(32, uuid2.length());
        assertTrue(uuid1.matches("[0-9a-f]+")); // UUID应该只包含十六进制字符
        assertTrue(uuid2.matches("[0-9a-f]+"));
    }

    @Test
    void testGetUuIdMultipleTimes() {
        // 测试多次调用确保不重复
        String[] uuids = new String[10];
        for (int i = 0; i < 10; i++) {
            uuids[i] = IdUtils.getUuId();
        }
        
        // 检查所有UUID都是唯一的
        for (int i = 0; i < 10; i++) {
            for (int j = i + 1; j < 10; j++) {
                assertNotEquals(uuids[i], uuids[j]);
            }
        }
    }
}