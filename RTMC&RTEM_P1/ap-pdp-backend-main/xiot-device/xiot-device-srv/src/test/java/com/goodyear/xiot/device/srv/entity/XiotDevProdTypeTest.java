package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevProdType;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevProdTypeTest {

    @Test
    void testXiotDevProdTypeGettersAndSetters() {
        // Given
        XiotDevProdType prodType = new XiotDevProdType();
        LocalDateTime now = LocalDateTime.now();

        // When
        prodType.setProdTypeId(1L);
        prodType.setTenantId(100L);
        prodType.setParentId(0L);
        prodType.setProdTypeName("Test Type");
        prodType.setProdTypeNo("TT001");
        prodType.setRemark("Test remark");
        prodType.setUpdateTime(now);
        prodType.setCreateTime(now);

        // Then
        assertEquals(1L, prodType.getProdTypeId());
        assertEquals(100L, prodType.getTenantId());
        assertEquals(0L, prodType.getParentId());
        assertEquals("Test Type", prodType.getProdTypeName());
        assertEquals("TT001", prodType.getProdTypeNo());
        assertEquals("Test remark", prodType.getRemark());
        assertEquals(now, prodType.getUpdateTime());
        assertEquals(now, prodType.getCreateTime());
    }

    @Test
    void testXiotDevProdTypePkVal() {
        // Given
        XiotDevProdType prodType = new XiotDevProdType();
        prodType.setProdTypeId(1L);

        // When
        Serializable pkVal = prodType.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevProdTypeDefaultValues() {
        // Given
        XiotDevProdType prodType = new XiotDevProdType();

        // When & Then
        assertNull(prodType.getProdTypeId());
        assertNull(prodType.getTenantId());
        assertNull(prodType.getParentId());
        assertNull(prodType.getProdTypeName());
        assertNull(prodType.getProdTypeNo());
        assertNull(prodType.getRemark());
        assertNull(prodType.getUpdateTime());
        assertNull(prodType.getCreateTime());
    }
}