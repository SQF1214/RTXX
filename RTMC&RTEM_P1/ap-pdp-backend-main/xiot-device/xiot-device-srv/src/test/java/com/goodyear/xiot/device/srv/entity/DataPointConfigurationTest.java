package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DataPointConfigurationTest {

    @Test
    void testGetDataPointConfigurationGettersAndSetters() {
        // Given
        DataPointConfiguration config = new DataPointConfiguration();

        // When
        config.setId(1);
        config.setDataPointId("P-E-3-PH-1");
        config.setDataPointType("PH");
        config.setSensorId("S-E-3-PH-1");
        config.setDataType("float");
        config.setUnit("PH");
        config.setRangeValue("1~12");
        config.setRemark("Test remark");
        config.setCreateTime(LocalDateTime.now());
        config.setUpdateTime(LocalDateTime.now());

        // Then
        assertEquals(1, config.getId());
        assertEquals("P-E-3-PH-1", config.getDataPointId());
        assertEquals("PH", config.getDataPointType());
        assertEquals("S-E-3-PH-1", config.getSensorId());
        assertEquals("float", config.getDataType());
        assertEquals("PH", config.getUnit());
        assertEquals("1~12", config.getRangeValue());
        assertEquals("Test remark", config.getRemark());
        assertNotNull(config.getCreateTime());
        assertNotNull(config.getUpdateTime());
    }

    @Test
    void testGetDataPointConfigurationPkVal() {
        // Given
        DataPointConfiguration config = new DataPointConfiguration();
        config.setId(1);

        // When
        Serializable pkVal = config.pkVal();

        // Then
        assertEquals(1, pkVal);
    }

    @Test
    void testGetDataPointConfigurationDefaultValues() {
        // Given
        DataPointConfiguration config = new DataPointConfiguration();

        // When & Then
        assertNull(config.getId());
        assertNull(config.getDataPointId());
        assertNull(config.getDataPointType());
        assertNull(config.getSensorId());
        assertNull(config.getDataType());
        assertNull(config.getUnit());
        assertNull(config.getRangeValue());
        assertNull(config.getRemark());
        assertNull(config.getCreateTime());
        assertNull(config.getUpdateTime());
    }
}