package com.goodyear.xiot.device.srv.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevFirmwareTest {

    @Test
    void testXiotDevFirmwareGettersAndSetters() {
        // Given
        XiotDevFirmware firmware = new XiotDevFirmware();

        // When
        firmware.setId(1L);
        firmware.setTenantId(100L);
        firmware.setProdId(200L);
        firmware.setVersion("1.0.0");
        firmware.setUrl("http://example.com/firmware.bin");
        firmware.setCreateTime(LocalDateTime.now());

        // Then
        assertEquals(1L, firmware.getId());
        assertEquals(100L, firmware.getTenantId());
        assertEquals(200L, firmware.getProdId());
        assertEquals("1.0.0", firmware.getVersion());
        assertEquals("http://example.com/firmware.bin", firmware.getUrl());
        assertNotNull(firmware.getCreateTime());
    }

    @Test
    void testXiotDevFirmwarePkVal() {
        // Given
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(1L);

        // When
        Serializable pkVal = firmware.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevFirmwareDefaultValues() {
        // Given
        XiotDevFirmware firmware = new XiotDevFirmware();

        // When & Then
        assertNull(firmware.getId());
        assertNull(firmware.getTenantId());
        assertNull(firmware.getProdId());
        assertNull(firmware.getVersion());
        assertNull(firmware.getUrl());
        assertNull(firmware.getCreateTime());
    }
}