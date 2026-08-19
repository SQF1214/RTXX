package com.goodyear.xiot.device.srv.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevShareTest {

    @Test
    void testXiotDevShareGettersAndSetters() {
        // Given
        XiotDevShare share = new XiotDevShare();
        LocalDateTime now = LocalDateTime.now();

        // When
        share.setId(1L);
        share.setName("Test Share");
        share.setMethod("GET");
        share.setPath("/api/test");
        share.setDetail("Test detail");
        share.setRemark("Test remark");
        share.setIsSecret(1);
        share.setSecret("test_secret");
        share.setCreateTime(now);

        // Then
        assertEquals(1L, share.getId());
        assertEquals("Test Share", share.getName());
        assertEquals("GET", share.getMethod());
        assertEquals("/api/test", share.getPath());
        assertEquals("Test detail", share.getDetail());
        assertEquals("Test remark", share.getRemark());
        assertEquals(1, share.getIsSecret());
        assertEquals("test_secret", share.getSecret());
        assertEquals(now, share.getCreateTime());
    }

    @Test
    void testXiotDevSharePkVal() {
        // Given
        XiotDevShare share = new XiotDevShare();

        // When
        Serializable pkVal = share.pkVal();

        // Then
        assertNull(pkVal);
    }

    @Test
    void testXiotDevShareDefaultValues() {
        // Given
        XiotDevShare share = new XiotDevShare();

        // When & Then
        assertNull(share.getId());
        assertNull(share.getName());
        assertNull(share.getMethod());
        assertNull(share.getPath());
        assertNull(share.getDetail());
        assertNull(share.getRemark());
        assertNull(share.getIsSecret());
        assertNull(share.getSecret());
        assertNull(share.getCreateTime());
    }
}