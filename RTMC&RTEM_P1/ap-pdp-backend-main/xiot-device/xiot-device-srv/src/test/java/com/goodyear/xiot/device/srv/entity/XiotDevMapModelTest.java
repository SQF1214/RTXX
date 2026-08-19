package com.goodyear.xiot.device.srv.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevMapModelTest {

    @Test
    void testXiotDevMapModelGettersAndSetters() {
        // Given
        XiotDevMapModel mapModel = new XiotDevMapModel();

        // When
        mapModel.setId(1L);
        mapModel.setDevId(100L);
        mapModel.setSign("test_sign");
        mapModel.setName("Test Map Model");

        // Then
        assertEquals(1L, mapModel.getId());
        assertEquals(100L, mapModel.getDevId());
        assertEquals("test_sign", mapModel.getSign());
        assertEquals("Test Map Model", mapModel.getName());
    }

    @Test
    void testXiotDevMapModelPkVal() {
        // Given
        XiotDevMapModel mapModel = new XiotDevMapModel();
        mapModel.setId(1L);

        // When
        Serializable pkVal = mapModel.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevMapModelDefaultValues() {
        // Given
        XiotDevMapModel mapModel = new XiotDevMapModel();

        // When & Then
        assertNull(mapModel.getId());
        assertNull(mapModel.getDevId());
        assertNull(mapModel.getSign());
        assertNull(mapModel.getName());
    }
}