package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevPerms;
import org.junit.jupiter.api.Test;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevPermsTest {

    @Test
    void testXiotDevPermsGettersAndSetters() {
        // Given
        XiotDevPerms perms = new XiotDevPerms();

        // When
        perms.setId(1L);
        perms.setTenantId(100L);
        perms.setUserId(200L);
        perms.setUserType("user");
        perms.setPermId(300L);
        perms.setPermType("device");

        // Then
        assertEquals(1L, perms.getId());
        assertEquals(100L, perms.getTenantId());
        assertEquals(200L, perms.getUserId());
        assertEquals("user", perms.getUserType());
        assertEquals(300L, perms.getPermId());
        assertEquals("device", perms.getPermType());
    }

    @Test
    void testXiotDevPermsPkVal() {
        // Given
        XiotDevPerms perms = new XiotDevPerms();
        perms.setId(1L);

        // When
        Serializable pkVal = perms.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevPermsDefaultValues() {
        // Given
        XiotDevPerms perms = new XiotDevPerms();

        // When & Then
        assertNull(perms.getId());
        assertNull(perms.getTenantId());
        assertNull(perms.getUserId());
        assertNull(perms.getUserType());
        assertNull(perms.getPermId());
        assertNull(perms.getPermType());
    }
}