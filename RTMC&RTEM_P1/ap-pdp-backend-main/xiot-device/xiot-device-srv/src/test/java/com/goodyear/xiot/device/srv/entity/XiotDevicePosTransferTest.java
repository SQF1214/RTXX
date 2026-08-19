package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevicePosTransfer;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevicePosTransferTest {

    @Test
    void testXiotDevicePosTransferGettersAndSetters() {
        // Given
        XiotDevicePosTransfer transfer = new XiotDevicePosTransfer();
        LocalDateTime createTime = LocalDateTime.now();

        // When
        transfer.setId(1L);
        transfer.setDevId(100L);
        transfer.setSourcePosId("SOURCE123");
        transfer.setTargetPosId("TARGET456");
        transfer.setCreateTime(createTime);
        transfer.setDescription("Test transfer");
        transfer.setCreateBy(1000L);

        // Then
        assertEquals(1L, transfer.getId());
        assertEquals(100L, transfer.getDevId());
        assertEquals("SOURCE123", transfer.getSourcePosId());
        assertEquals("TARGET456", transfer.getTargetPosId());
        assertEquals(createTime, transfer.getCreateTime());
        assertEquals("Test transfer", transfer.getDescription());
        assertEquals(1000L, transfer.getCreateBy());
    }

    @Test
    void testXiotDevicePosTransferPkVal() {
        // Given
        XiotDevicePosTransfer transfer = new XiotDevicePosTransfer();
        transfer.setId(1L);

        // When
        Serializable pkVal = transfer.pkVal();

        // Then
        assertNull(pkVal); // The pkVal method is overridden to return null in the entity
    }

    @Test
    void testXiotDevicePosTransferDefaultValues() {
        // Given
        XiotDevicePosTransfer transfer = new XiotDevicePosTransfer();

        // When & Then
        assertNull(transfer.getId());
        assertNull(transfer.getDevId());
        assertNull(transfer.getSourcePosId());
        assertNull(transfer.getTargetPosId());
        assertNull(transfer.getCreateTime());
        assertNull(transfer.getDescription());
        assertNull(transfer.getCreateBy());
    }
}