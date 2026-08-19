package com.goodyear.xiot.device.srv.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevOfflineTest {

    @Test
    void testXiotDevOfflineGettersAndSetters() {
        // Given
        XiotDevOffline offline = new XiotDevOffline();
        LocalDateTime now = LocalDateTime.now();

        // When
        offline.setId(1L);
        offline.setDevId(100L);
        offline.setCreateTime(now);

        // Then
        assertEquals(1L, offline.getId());
        assertEquals(100L, offline.getDevId());
        assertEquals(now, offline.getCreateTime());
    }

    @Test
    void testXiotDevOfflinePkVal() {
        // Given
        XiotDevOffline offline = new XiotDevOffline();
        offline.setId(1L);

        // When
        Serializable pkVal = offline.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevOfflineDefaultValues() {
        // Given
        XiotDevOffline offline = new XiotDevOffline();

        // When & Then
        assertNull(offline.getId());
        assertNull(offline.getDevId());
        assertNull(offline.getCreateTime());
    }
}