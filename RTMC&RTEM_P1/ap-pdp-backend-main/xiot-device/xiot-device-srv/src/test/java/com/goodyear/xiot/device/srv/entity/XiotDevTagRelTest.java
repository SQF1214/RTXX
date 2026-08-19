package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevTagRel;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevTagRelTest {

    @Test
    void testXiotDevTagRelGettersAndSetters() {
        // Given
        XiotDevTagRel tagRel = new XiotDevTagRel();
        LocalDateTime now = LocalDateTime.now();

        // When
        tagRel.setId(1L);
        tagRel.setTagId(100L);
        tagRel.setProdId(200L);
        tagRel.setDevId(300L);
        tagRel.setRelId("REL001");
        tagRel.setCreateTime(now);
        tagRel.setUpdateTime(now);

        // Then
        assertEquals(1L, tagRel.getId());
        assertEquals(100L, tagRel.getTagId());
        assertEquals(200L, tagRel.getProdId());
        assertEquals(300L, tagRel.getDevId());
        assertEquals("REL001", tagRel.getRelId());
        assertEquals(now, tagRel.getCreateTime());
        assertEquals(now, tagRel.getUpdateTime());
    }

    @Test
    void testXiotDevTagRelPkVal() {
        // Given
        XiotDevTagRel tagRel = new XiotDevTagRel();
        tagRel.setId(1L);

        // When
        Serializable pkVal = tagRel.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevTagRelDefaultValues() {
        // Given
        XiotDevTagRel tagRel = new XiotDevTagRel();

        // When & Then
        assertNull(tagRel.getId());
        assertNull(tagRel.getTagId());
        assertNull(tagRel.getProdId());
        assertNull(tagRel.getDevId());
        assertNull(tagRel.getRelId());
        assertNull(tagRel.getCreateTime());
        assertNull(tagRel.getUpdateTime());
    }
}