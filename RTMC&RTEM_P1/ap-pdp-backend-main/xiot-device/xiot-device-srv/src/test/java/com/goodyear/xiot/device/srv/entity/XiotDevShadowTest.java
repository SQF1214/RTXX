package com.goodyear.xiot.device.srv.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevShadowTest {

    @Test
    void testXiotDevShadowGettersAndSetters() {
        // Given
        XiotDevShadow shadow = new XiotDevShadow();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime executeTime = now.plusMinutes(5);

        // When
        shadow.setId(1);
        shadow.setTenantId(100L);
        shadow.setDevNo("DEV001");
        shadow.setCreateTime(now);
        shadow.setExecuteTime(executeTime);
        shadow.setStatus(1);
        shadow.setParams("{\"key\":\"value\"}");
        shadow.setReturnData("{\"result\":\"success\"}");
        shadow.setType(2);

        // Then
        assertEquals(1, shadow.getId());
        assertEquals(100L, shadow.getTenantId());
        assertEquals("DEV001", shadow.getDevNo());
        assertEquals(now, shadow.getCreateTime());
        assertEquals(executeTime, shadow.getExecuteTime());
        assertEquals(1, shadow.getStatus());
        assertEquals("{\"key\":\"value\"}", shadow.getParams());
        assertEquals("{\"result\":\"success\"}", shadow.getReturnData());
        assertEquals(2, shadow.getType());
    }

    @Test
    void testXiotDevShadowPkVal() {
        // Given
        XiotDevShadow shadow = new XiotDevShadow();

        // When
        Serializable pkVal = shadow.pkVal();

        // Then
        assertNull(pkVal);
    }

    @Test
    void testXiotDevShadowDefaultValues() {
        // Given
        XiotDevShadow shadow = new XiotDevShadow();

        // When & Then
        assertNull(shadow.getId());
        assertNull(shadow.getTenantId());
        assertNull(shadow.getDevNo());
        assertNull(shadow.getCreateTime());
        assertNull(shadow.getExecuteTime());
        assertNull(shadow.getStatus());
        assertNull(shadow.getParams());
        assertNull(shadow.getReturnData());
        assertNull(shadow.getType());
    }
}