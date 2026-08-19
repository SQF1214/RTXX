package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.ExtruderStatus;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ExtruderStatusTest {

    @Test
    void testExtruderStatusGettersAndSetters() {
        // Given
        ExtruderStatus status = new ExtruderStatus();
        LocalDateTime startTime = LocalDateTime.now();
        LocalDateTime endTime = startTime.plusHours(1);

        // When
        status.setId(1L);
        status.setPcode("PCODE123");
        status.setProdSpeedTakeaway("100");
        status.setDeviceNo("DEV456");
        status.setLineInProd("1");
        status.setDownSeconds(1800L);
        status.setStartTime(startTime);
        status.setEndTime(endTime);
        status.setProductNo("PROD789");

        // Then
        assertEquals(1L, status.getId());
        assertEquals("PCODE123", status.getPcode());
        assertEquals("100", status.getProdSpeedTakeaway());
        assertEquals("DEV456", status.getDeviceNo());
        assertEquals("1", status.getLineInProd());
        assertEquals(1800L, status.getDownSeconds());
        assertEquals(startTime, status.getStartTime());
        assertEquals(endTime, status.getEndTime());
        assertEquals("PROD789", status.getProductNo());
    }

    @Test
    void testExtruderStatusPkVal() {
        // Given
        ExtruderStatus status = new ExtruderStatus();
        status.setId(1L);

        // When
        Serializable pkVal = status.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testExtruderStatusDefaultValues() {
        // Given
        ExtruderStatus status = new ExtruderStatus();

        // When & Then
        assertNull(status.getId());
        assertNull(status.getPcode());
        assertNull(status.getProdSpeedTakeaway());
        assertNull(status.getDeviceNo());
        assertNull(status.getLineInProd());
        assertNull(status.getDownSeconds());
        assertNull(status.getStartTime());
        assertNull(status.getEndTime());
        assertNull(status.getProductNo());
    }
}