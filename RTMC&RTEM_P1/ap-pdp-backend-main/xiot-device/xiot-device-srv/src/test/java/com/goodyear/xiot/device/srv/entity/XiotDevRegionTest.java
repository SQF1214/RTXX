package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevRegion;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevRegionTest {

    @Test
    void testXiotDevRegionGettersAndSetters() {
        // Given
        XiotDevRegion region = new XiotDevRegion();
        LocalDateTime now = LocalDateTime.now();

        // When
        region.setRegionId(1L);
        region.setTenantId(100L);
        region.setProvince("Test Province");
        region.setCity("Test City");
        region.setDistrict("Test District");
        region.setStreet("Test Street");
        region.setCommunity("Test Community");
        region.setMapCenter("{\"type\":\"Point\", \"x\":100, \"y\":200}");
        region.setRegionName("Test Region");
        region.setCreateUser(200L);
        region.setUpdateUser(300L);
        region.setUpdateTime(now);
        region.setCreateTime(now);

        // Then
        assertEquals(1L, region.getRegionId());
        assertEquals(100L, region.getTenantId());
        assertEquals("Test Province", region.getProvince());
        assertEquals("Test City", region.getCity());
        assertEquals("Test District", region.getDistrict());
        assertEquals("Test Street", region.getStreet());
        assertEquals("Test Community", region.getCommunity());
        assertEquals("{\"type\":\"Point\", \"x\":100, \"y\":200}", region.getMapCenter());
        assertEquals("Test Region", region.getRegionName());
        assertEquals(200L, region.getCreateUser());
        assertEquals(300L, region.getUpdateUser());
        assertEquals(now, region.getUpdateTime());
        assertEquals(now, region.getCreateTime());
    }

    @Test
    void testXiotDevRegionPkVal() {
        // Given
        XiotDevRegion region = new XiotDevRegion();
        region.setRegionId(1L);

        // When
        Serializable pkVal = region.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevRegionDefaultValues() {
        // Given
        XiotDevRegion region = new XiotDevRegion();

        // When & Then
        assertNull(region.getRegionId());
        assertNull(region.getTenantId());
        assertNull(region.getProvince());
        assertNull(region.getCity());
        assertNull(region.getDistrict());
        assertNull(region.getStreet());
        assertNull(region.getCommunity());
        assertNull(region.getMapCenter());
        assertNull(region.getRegionName());
        assertNull(region.getCreateUser());
        assertNull(region.getUpdateUser());
        assertNull(region.getUpdateTime());
        assertNull(region.getCreateTime());
    }
}