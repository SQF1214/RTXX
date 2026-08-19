package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.EquipmentConfiguration;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentConfigurationTest {

    @Test
    void testEquipmentConfigurationGettersAndSetters() {
        // Given
        EquipmentConfiguration config = new EquipmentConfiguration();
        LocalDateTime now = LocalDateTime.now();

        // When
        config.setId(1);
        config.setSapFunctionalLocation("SAP123");
        config.setSubPartId("SUB456");
        config.setSubPartName("Test Sub Part");
        config.setPlant("Plant1");
        config.setMu("MU1");
        config.setArea("Area1");
        config.setEquipmentName("Equipment1");
        config.setEquipmentPartName("Part1");
        config.setPictureUrl("http://example.com/pic.jpg");
        config.setCreateTime(now);
        config.setUpdateTime(now);

        // Then
        assertEquals(1, config.getId());
        assertEquals("SAP123", config.getSapFunctionalLocation());
        assertEquals("SUB456", config.getSubPartId());
        assertEquals("Test Sub Part", config.getSubPartName());
        assertEquals("Plant1", config.getPlant());
        assertEquals("MU1", config.getMu());
        assertEquals("Area1", config.getArea());
        assertEquals("Equipment1", config.getEquipmentName());
        assertEquals("Part1", config.getEquipmentPartName());
        assertEquals("http://example.com/pic.jpg", config.getPictureUrl());
        assertEquals(now, config.getCreateTime());
        assertEquals(now, config.getUpdateTime());
    }

    @Test
    void testEquipmentConfigurationPkVal() {
        // Given
        EquipmentConfiguration config = new EquipmentConfiguration();
        config.setId(1);

        // When
        Serializable pkVal = config.pkVal();

        // Then
        assertEquals(1, pkVal);
    }

    @Test
    void testEquipmentConfigurationDefaultValues() {
        // Given
        EquipmentConfiguration config = new EquipmentConfiguration();

        // When & Then
        assertNull(config.getId());
        assertNull(config.getSapFunctionalLocation());
        assertNull(config.getSubPartId());
        assertNull(config.getSubPartName());
        assertNull(config.getPlant());
        assertNull(config.getMu());
        assertNull(config.getArea());
        assertNull(config.getEquipmentName());
        assertNull(config.getEquipmentPartName());
        assertNull(config.getPictureUrl());
        assertNull(config.getCreateTime());
        assertNull(config.getUpdateTime());
    }
}