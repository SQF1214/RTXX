package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevTag;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevTagTest {

    @Test
    void testXiotDevTagGettersAndSetters() {
        // Given
        XiotDevTag tag = new XiotDevTag();
        LocalDateTime now = LocalDateTime.now();

        // When
        tag.setId(1L);
        tag.setTenantId(100L);
        tag.setTagType("device");
        tag.setTagKey("location");
        tag.setTagValue("warehouse");
        tag.setCreateTime(now);
        tag.setUpdateTime(now);

        // Then
        assertEquals(1L, tag.getId());
        assertEquals(100L, tag.getTenantId());
        assertEquals("device", tag.getTagType());
        assertEquals("location", tag.getTagKey());
        assertEquals("warehouse", tag.getTagValue());
        assertEquals(now, tag.getCreateTime());
        assertEquals(now, tag.getUpdateTime());
    }

    @Test
    void testXiotDevTagPkVal() {
        // Given
        XiotDevTag tag = new XiotDevTag();
        tag.setId(1L);

        // When
        Serializable pkVal = tag.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevTagDefaultValues() {
        // Given
        XiotDevTag tag = new XiotDevTag();

        // When & Then
        assertNull(tag.getId());
        assertNull(tag.getTenantId());
        assertNull(tag.getTagType());
        assertNull(tag.getTagKey());
        assertNull(tag.getTagValue());
        assertNull(tag.getCreateTime());
        assertNull(tag.getUpdateTime());
    }
}