package com.goodyear.xiot.device.srv.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevProdTest {

    @Test
    void testXiotDevProdGettersAndSetters() {
        // Given
        XiotDevProd prod = new XiotDevProd();

        // When
        prod.setProdId(1L);
        prod.setTenantId(100L);
        prod.setProdNo("PROD001");
        prod.setProdName("Test Product");
        prod.setProdTypeId(200L);
        prod.setProdCompany("Test Company");
        prod.setNodeType(0);
        prod.setNetworkType(1);
        prod.setVerifyType(0);
        prod.setIsDelete("0");
        prod.setRemark("Test remark");
        prod.setUpdateTime(LocalDateTime.now());
        prod.setCreateTime(LocalDateTime.now());
        prod.setIsStandard("1");
        prod.setHeart(300L);
        prod.setProtocolId(300L);

        // Then
        assertEquals(1L, prod.getProdId());
        assertEquals(100L, prod.getTenantId());
        assertEquals("PROD001", prod.getProdNo());
        assertEquals("Test Product", prod.getProdName());
        assertEquals(200L, prod.getProdTypeId());
        assertEquals("Test Company", prod.getProdCompany());
        assertEquals(0, prod.getNodeType());
        assertEquals(1, prod.getNetworkType());
        assertEquals(0, prod.getVerifyType());
        assertEquals("0", prod.getIsDelete());
        assertEquals("Test remark", prod.getRemark());
        assertNotNull(prod.getUpdateTime());
        assertNotNull(prod.getCreateTime());
        assertEquals("1", prod.getIsStandard());
        assertEquals(300L, prod.getHeart());
        assertEquals(300L, prod.getProtocolId());
    }

    @Test
    void testXiotDevProdPkVal() {
        // Given
        XiotDevProd prod = new XiotDevProd();
        prod.setProdId(1L);

        // When
        Serializable pkVal = prod.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevProdDefaultValues() {
        // Given
        XiotDevProd prod = new XiotDevProd();

        // When & Then
        assertNull(prod.getProdId());
        assertNull(prod.getTenantId());
        assertNull(prod.getProdNo());
        assertNull(prod.getProdName());
        assertNull(prod.getProdTypeId());
        assertNull(prod.getProdCompany());
        assertNull(prod.getNodeType());
        assertNull(prod.getNetworkType());
        assertNull(prod.getVerifyType());
        assertNull(prod.getIsDelete());
        assertNull(prod.getRemark());
        assertNull(prod.getUpdateTime());
        assertNull(prod.getCreateTime());
        assertNull(prod.getIsStandard());
        assertNull(prod.getHeart());
        assertNull(prod.getProtocolId());
    }
}