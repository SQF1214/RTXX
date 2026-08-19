package com.goodyear.xiot.base.utils;

import org.junit.Test;
import static org.junit.Assert.*;

public class HttpMethodTest {

    @Test
    public void testHttpMethodEnumValues() {
        // 验证枚举值
        assertEquals(4, HttpMethod.values().length);
        
        // 验证每个枚举值
        assertNotNull(HttpMethod.Get);
        assertNotNull(HttpMethod.POST);
        assertNotNull(HttpMethod.DELETE);
        assertNotNull(HttpMethod.PUT);
        
        // 验证枚举值的名称
        assertEquals("Get", HttpMethod.Get.name());
        assertEquals("POST", HttpMethod.POST.name());
        assertEquals("DELETE", HttpMethod.DELETE.name());
        assertEquals("PUT", HttpMethod.PUT.name());
    }

    @Test
    public void testHttpMethodOrdinal() {
        // 验证枚举值的序数
        assertEquals(0, HttpMethod.Get.ordinal());
        assertEquals(1, HttpMethod.POST.ordinal());
        assertEquals(2, HttpMethod.DELETE.ordinal());
        assertEquals(3, HttpMethod.PUT.ordinal());
    }

    @Test
    public void testHttpMethodValueOf() {
        // 验证通过名称获取枚举值
        assertEquals(HttpMethod.Get, HttpMethod.valueOf("Get"));
        assertEquals(HttpMethod.POST, HttpMethod.valueOf("POST"));
        assertEquals(HttpMethod.DELETE, HttpMethod.valueOf("DELETE"));
        assertEquals(HttpMethod.PUT, HttpMethod.valueOf("PUT"));
    }
}