package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PsMonitorRangeTest {

    @Test
    void testPsMonitorRangeGettersAndSetters() {
        // Given
        PsMonitorRange range = new PsMonitorRange();
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime updateTime = LocalDateTime.now();

        // When
        range.setMonitorRangeId(1L);
        range.setRangeParentId(10L);
        range.setRangeType("Type1");
        range.setMonitorRangeName("Range 1");
        range.setArea(100.5);
        range.setCreateTime(createTime);
        range.setUpdateTime(updateTime);
        range.setCreateBy(1000L);

        // Then
        assertEquals(1L, range.getMonitorRangeId());
        assertEquals(10L, range.getRangeParentId());
        assertEquals("Type1", range.getRangeType());
        assertEquals("Range 1", range.getMonitorRangeName());
        assertEquals(100.5, range.getArea());
        assertEquals(createTime, range.getCreateTime());
        assertEquals(updateTime, range.getUpdateTime());
        assertEquals(1000L, range.getCreateBy());
    }

    @Test
    void testPsMonitorRangePkVal() {
        // Given
        PsMonitorRange range = new PsMonitorRange();
        range.setMonitorRangeId(1L);

        // When
        Serializable pkVal = range.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testPsMonitorRangeDefaultValues() {
        // Given
        PsMonitorRange range = new PsMonitorRange();

        // When & Then
        assertNull(range.getMonitorRangeId());
        assertNull(range.getRangeParentId());
        assertNull(range.getRangeType());
        assertNull(range.getMonitorRangeName());
        assertNull(range.getArea());
        assertNull(range.getCreateTime());
        assertNull(range.getUpdateTime());
        assertNull(range.getCreateBy());
    }
}