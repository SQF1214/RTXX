package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevRegionDevice;
import org.junit.jupiter.api.Test;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevRegionDeviceTest {

    @Test
    void testXiotDevRegionDeviceGettersAndSetters() {
        // Given
        XiotDevRegionDevice regionDevice = new XiotDevRegionDevice();

        // When
        regionDevice.setId(1L);
        regionDevice.setRegionId(100L);
        regionDevice.setDeviceId(200L);

        // Then
        assertEquals(1L, regionDevice.getId());
        assertEquals(100L, regionDevice.getRegionId());
        assertEquals(200L, regionDevice.getDeviceId());
    }

    @Test
    void testXiotDevRegionDevicePkVal() {
        // Given
        XiotDevRegionDevice regionDevice = new XiotDevRegionDevice();
        regionDevice.setId(1L);

        // When
        Serializable pkVal = regionDevice.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevRegionDeviceDefaultValues() {
        // Given
        XiotDevRegionDevice regionDevice = new XiotDevRegionDevice();

        // When & Then
        assertNull(regionDevice.getId());
        assertNull(regionDevice.getRegionId());
        assertNull(regionDevice.getDeviceId());
    }
}