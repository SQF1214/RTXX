package com.goodyear.xiot.device.srv.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevProtocolTest {

    @Test
    void testXiotDevProtocolGettersAndSetters() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();
        LocalDate now = LocalDate.now();

        // When
        protocol.setId(1L);
        protocol.setName("Test Protocol");
        protocol.setUrl("http://test.com");
        protocol.setCreateDate(now);
        protocol.setCreateBy(100L);
        protocol.setMode("TCP");

        // Then
        assertEquals(1L, protocol.getId());
        assertEquals("Test Protocol", protocol.getName());
        assertEquals("http://test.com", protocol.getUrl());
        assertEquals(now, protocol.getCreateDate());
        assertEquals(100L, protocol.getCreateBy());
        assertEquals("TCP", protocol.getMode());
    }

    @Test
    void testXiotDevProtocolPkVal() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);

        // When
        Serializable pkVal = protocol.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevProtocolDefaultValues() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();

        // When & Then
        assertNull(protocol.getId());
        assertNull(protocol.getName());
        assertNull(protocol.getUrl());
        assertNull(protocol.getCreateDate());
        assertNull(protocol.getCreateBy());
        assertNull(protocol.getMode());
    }
}