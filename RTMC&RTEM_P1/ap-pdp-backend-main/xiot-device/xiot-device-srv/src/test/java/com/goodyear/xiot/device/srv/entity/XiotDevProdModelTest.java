package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevProdModelTest {

    @Test
    void testXiotDevProdModelGettersAndSetters() {
        // Given
        XiotDevProdModel prodModel = new XiotDevProdModel();
        LocalDateTime now = LocalDateTime.now();

        // When
        prodModel.setId(1L);
        prodModel.setProdId(100L);
        prodModel.setProdModel("Test Model");
        prodModel.setVerNo("1.0.0");
        prodModel.setVerRemark("Test version");
        prodModel.setUpdateTime(now);
        prodModel.setCreateTime(now);

        // Then
        assertEquals(1L, prodModel.getId());
        assertEquals(100L, prodModel.getProdId());
        assertEquals("Test Model", prodModel.getProdModel());
        assertEquals("1.0.0", prodModel.getVerNo());
        assertEquals("Test version", prodModel.getVerRemark());
        assertEquals(now, prodModel.getUpdateTime());
        assertEquals(now, prodModel.getCreateTime());
    }

    @Test
    void testXiotDevProdModelPkVal() {
        // Given
        XiotDevProdModel prodModel = new XiotDevProdModel();
        prodModel.setId(1L);

        // When
        Serializable pkVal = prodModel.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testXiotDevProdModelDefaultValues() {
        // Given
        XiotDevProdModel prodModel = new XiotDevProdModel();

        // When & Then
        assertNull(prodModel.getId());
        assertNull(prodModel.getProdId());
        assertNull(prodModel.getProdModel());
        assertNull(prodModel.getVerNo());
        assertNull(prodModel.getVerRemark());
        assertNull(prodModel.getUpdateTime());
        assertNull(prodModel.getCreateTime());
    }
}