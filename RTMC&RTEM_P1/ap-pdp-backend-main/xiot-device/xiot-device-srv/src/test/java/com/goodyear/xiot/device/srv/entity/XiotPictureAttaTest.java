package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotPictureAtta;
import org.junit.jupiter.api.Test;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.*;

class XiotPictureAttaTest {

    @Test
    void testXiotPictureAttaGettersAndSetters() {
        // Given
        XiotPictureAtta atta = new XiotPictureAtta();

        // When
        atta.setId(1L);
        atta.setPicData("Picture data");

        // Then
        assertEquals(1L, atta.getId());
        assertEquals("Picture data", atta.getPicData());
    }

    @Test
    void testXiotPictureAttaPkVal() {
        // Given
        XiotPictureAtta atta = new XiotPictureAtta();
        atta.setId(1L);

        // When
        Serializable pkVal = atta.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotPictureAttaDefaultValues() {
        // Given
        XiotPictureAtta atta = new XiotPictureAtta();

        // When & Then
        assertNull(atta.getId());
        assertNull(atta.getPicData());
    }
}