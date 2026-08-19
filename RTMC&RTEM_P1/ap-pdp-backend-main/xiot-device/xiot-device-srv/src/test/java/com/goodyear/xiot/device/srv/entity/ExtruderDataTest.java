package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.ExtruderData;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ExtruderDataTest {

    @Test
    void testExtruderDataGettersAndSetters() {
        // Given
        ExtruderData data = new ExtruderData();
        LocalDateTime startTime = LocalDateTime.now();
        LocalDateTime endTime = startTime.plusHours(1);

        // When
        data.setId(1L);
        data.setPcode("PCODE123");
        data.setProdSpeedTakeaway("100");
        data.setDeviceNo("DEV456");
        data.setLineInProd("1");
        data.setSeconds(3600L);
        data.setStartTime(startTime);
        data.setEndTime(endTime);
        data.setProductNo("PROD789");

        // Then
        assertEquals(1L, data.getId());
        assertEquals("PCODE123", data.getPcode());
        assertEquals("100", data.getProdSpeedTakeaway());
        assertEquals("DEV456", data.getDeviceNo());
        assertEquals("1", data.getLineInProd());
        assertEquals(3600L, data.getSeconds());
        assertEquals(startTime, data.getStartTime());
        assertEquals(endTime, data.getEndTime());
        assertEquals("PROD789", data.getProductNo());
    }

    @Test
    void testExtruderDataPkVal() {
        // Given
        ExtruderData data = new ExtruderData();
        data.setId(1L);

        // When
        Serializable pkVal = data.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testExtruderDataDefaultValues() {
        // Given
        ExtruderData data = new ExtruderData();

        // When & Then
        assertNull(data.getId());
        assertNull(data.getPcode());
        assertNull(data.getProdSpeedTakeaway());
        assertNull(data.getDeviceNo());
        assertNull(data.getLineInProd());
        assertNull(data.getSeconds());
        assertNull(data.getStartTime());
        assertNull(data.getEndTime());
        assertNull(data.getProductNo());
    }
}