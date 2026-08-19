package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PsMonitorPosTest {

    @Test
    void testPsMonitorPosGettersAndSetters() {
        // Given
        PsMonitorPos pos = new PsMonitorPos();
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime updateTime = LocalDateTime.now();

        // When
        pos.setPosId("POS123");
        pos.setPosName("Position 1");
        pos.setMonitorObj("Object 1");
        pos.setMonitorIndex("Index 1");
        pos.setNodeId("NODE456");
        pos.setNodeCode("CODE789");
        pos.setPosX(10.5);
        pos.setPosY(20.5);
        pos.setLon(30.5);
        pos.setLat(40.5);
        pos.setMonitorRangeId(100L);
        pos.setStreetName("Street 1");
        pos.setRoad("Road 1");
        pos.setDescription("Description 1");
        pos.setCreateTime(createTime);
        pos.setUpdateTime(updateTime);
        pos.setRemark("Remark 1");
        pos.setIsDelete("0");
        pos.setY0000z(1.5f);
        pos.setY0000h(2.5f);
        pos.setCreateBy(1000L);

        // Then
        assertEquals("POS123", pos.getPosId());
        assertEquals("Position 1", pos.getPosName());
        assertEquals("Object 1", pos.getMonitorObj());
        assertEquals("Index 1", pos.getMonitorIndex());
        assertEquals("NODE456", pos.getNodeId());
        assertEquals("CODE789", pos.getNodeCode());
        assertEquals(10.5, pos.getPosX());
        assertEquals(20.5, pos.getPosY());
        assertEquals(30.5, pos.getLon());
        assertEquals(40.5, pos.getLat());
        assertEquals(100L, pos.getMonitorRangeId());
        assertEquals("Street 1", pos.getStreetName());
        assertEquals("Road 1", pos.getRoad());
        assertEquals("Description 1", pos.getDescription());
        assertEquals(createTime, pos.getCreateTime());
        assertEquals(updateTime, pos.getUpdateTime());
        assertEquals("Remark 1", pos.getRemark());
        assertEquals("0", pos.getIsDelete());
        assertEquals(1.5f, pos.getY0000z());
        assertEquals(2.5f, pos.getY0000h());
        assertEquals(1000L, pos.getCreateBy());
    }

    @Test
    void testPsMonitorPosPkVal() {
        // Given
        PsMonitorPos pos = new PsMonitorPos();
        pos.setPosId("POS123");

        // When
        Serializable pkVal = pos.pkVal();

        // Then
        assertEquals("POS123", pkVal);
    }

    @Test
    void testPsMonitorPosDefaultValues() {
        // Given
        PsMonitorPos pos = new PsMonitorPos();

        // When & Then
        assertNull(pos.getPosId());
        assertNull(pos.getPosName());
        assertNull(pos.getMonitorObj());
        assertNull(pos.getMonitorIndex());
        assertNull(pos.getNodeId());
        assertNull(pos.getNodeCode());
        assertNull(pos.getPosX());
        assertNull(pos.getPosY());
        assertNull(pos.getLon());
        assertNull(pos.getLat());
        assertNull(pos.getMonitorRangeId());
        assertNull(pos.getStreetName());
        assertNull(pos.getRoad());
        assertNull(pos.getDescription());
        assertNull(pos.getCreateTime());
        assertNull(pos.getUpdateTime());
        assertNull(pos.getRemark());
        assertNull(pos.getIsDelete());
        assertNull(pos.getY0000z());
        assertNull(pos.getY0000h());
        assertNull(pos.getCreateBy());
    }
}