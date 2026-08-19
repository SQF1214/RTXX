package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NumberUtilTest {

    @Test
    void testMakeNo() {
        String no1 = NumberUtil.makeNo();
        String no2 = NumberUtil.makeNo();
        
        assertNotNull(no1);
        assertNotNull(no2);
        assertEquals(32, no1.length()); // 17位时间 + 15位随机数
        assertEquals(32, no2.length());
        assertTrue(no1.matches("\\d{32}")); // 应该全是数字
    }

    @Test
    void testRandomUtil() {
        String random1 = NumberUtil.RandomUtil(10);
        String random2 = NumberUtil.RandomUtil(10);
        
        assertNotNull(random1);
        assertNotNull(random2);
        assertEquals(10, random1.length());
        assertEquals(10, random2.length());
        assertTrue(random1.matches("\\d{10}"));
        assertTrue(random2.matches("\\d{10}"));
        // 虽然理论上可能相等，但概率极低
        assertNotEquals(random1, random2);
    }

    @Test
    void testGetTimeStamp() {
        String timestamp = NumberUtil.getTimeStamp();
        assertNotNull(timestamp);
        assertTrue(timestamp.matches("\\d+")); // 应该是数字字符串
        assertTrue(timestamp.length() >= 10); // 时间戳应该至少10位
    }

    @Test
    void testNotEmpty() {
        assertTrue(NumberUtil.notEmpty(1));
        assertTrue(NumberUtil.notEmpty(0));
        assertTrue(NumberUtil.notEmpty(-1));
        assertFalse(NumberUtil.notEmpty(null));
    }

    @Test
    void testGetUUID() {
        String uuid1 = NumberUtil.getUUID();
        String uuid2 = NumberUtil.getUUID();
        
        assertNotNull(uuid1);
        assertNotNull(uuid2);
        assertEquals(32, uuid1.length()); // UUID去掉横线后应该是32个字符
        assertEquals(32, uuid2.length());
        assertNotEquals(uuid1, uuid2);
        assertTrue(uuid1.matches("[0-9a-f]+")); // UUID应该只包含十六进制字符
    }

    @Test
    void testCreateCharAndNumr() {
        String result = NumberUtil.createCharAndNumr(10);
        
        assertNotNull(result);
        assertEquals(10, result.length());
        assertTrue(result.matches("[0-9a-zA-Z]+")); // 应该只包含数字和字母
    }

    @Test
    void testCreateCharAndNumrWithZeroLength() {
        String result = NumberUtil.createCharAndNumr(0);
        assertEquals("", result);
    }
}