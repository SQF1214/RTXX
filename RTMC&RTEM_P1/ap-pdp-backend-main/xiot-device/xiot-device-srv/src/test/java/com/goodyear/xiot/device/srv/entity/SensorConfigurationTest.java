package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SensorConfigurationTest {

    @Test
    void testSensorConfigurationGettersAndSetters() {
        // Given
        SensorConfiguration config = new SensorConfiguration();
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime updateTime = LocalDateTime.now();

        // When
        config.setId(1);
        config.setSensorId("SENSOR123");
        config.setSensorName("Sensor 1");
        config.setSensorType("Type 1");
        config.setSapFunctionalLocation("SAP456");
        config.setSubPartId("SUB789");
        config.setSubPartName("Sub Part 1");
        config.setBelong("RTMC");
        config.setPosition("Position 1");
        config.setPictureUrl("http://example.com/pic.jpg");
        config.setCreateTime(createTime);
        config.setUpdateTime(updateTime);

        // Then
        assertEquals(1, config.getId());
        assertEquals("SENSOR123", config.getSensorId());
        assertEquals("Sensor 1", config.getSensorName());
        assertEquals("Type 1", config.getSensorType());
        assertEquals("SAP456", config.getSapFunctionalLocation());
        assertEquals("SUB789", config.getSubPartId());
        assertEquals("Sub Part 1", config.getSubPartName());
        assertEquals("RTMC", config.getBelong());
        assertEquals("Position 1", config.getPosition());
        assertEquals("http://example.com/pic.jpg", config.getPictureUrl());
        assertEquals(createTime, config.getCreateTime());
        assertEquals(updateTime, config.getUpdateTime());
    }

    @Test
    void testSensorConfigurationPkVal() {
        // Given
        SensorConfiguration config = new SensorConfiguration();
        config.setId(1);

        // When
        Serializable pkVal = config.pkVal();

        // Then
        assertEquals(1, pkVal);
    }

    @Test
    void testSensorConfigurationDefaultValues() {
        // Given
        SensorConfiguration config = new SensorConfiguration();

        // When & Then
        assertNull(config.getId());
        assertNull(config.getSensorId());
        assertNull(config.getSensorName());
        assertNull(config.getSensorType());
        assertNull(config.getSapFunctionalLocation());
        assertNull(config.getSubPartId());
        assertNull(config.getSubPartName());
        assertNull(config.getBelong());
        assertNull(config.getPosition());
        assertNull(config.getPictureUrl());
        assertNull(config.getCreateTime());
        assertNull(config.getUpdateTime());
    }
}