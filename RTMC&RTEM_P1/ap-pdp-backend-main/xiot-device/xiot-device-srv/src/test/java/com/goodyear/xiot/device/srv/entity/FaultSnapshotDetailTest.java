package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class FaultSnapshotDetailTest {

    @Test
    void testFaultSnapshotDetailGettersAndSetters() {
        // Given
        FaultSnapshotDetail detail = new FaultSnapshotDetail();
        Date createTime = new Date();
        Date updateTime = new Date();

        // When
        detail.setId(1L);
        detail.setSnapshotId(100L);
        detail.setEquipmentPartName("Equipment Part");
        detail.setEquipmentName("Equipment");
        detail.setSubPartName("Sub Part");
        detail.setArea("Area1");
        detail.setSensorId("SENSOR123");
        detail.setDataPointId("DP456");
        detail.setAlarmConId(200L);
        detail.setSyncType("0");
        detail.setCreateTime(createTime);
        detail.setUpdateTime(updateTime);

        // Then
        assertEquals(1L, detail.getId());
        assertEquals(100L, detail.getSnapshotId());
        assertEquals("Equipment Part", detail.getEquipmentPartName());
        assertEquals("Equipment", detail.getEquipmentName());
        assertEquals("Sub Part", detail.getSubPartName());
        assertEquals("Area1", detail.getArea());
        assertEquals("SENSOR123", detail.getSensorId());
        assertEquals("DP456", detail.getDataPointId());
        assertEquals(200L, detail.getAlarmConId());
        assertEquals("0", detail.getSyncType());
        assertEquals(createTime, detail.getCreateTime());
        assertEquals(updateTime, detail.getUpdateTime());
    }

    @Test
    void testFaultSnapshotDetailPkVal() {
        // Given
        FaultSnapshotDetail detail = new FaultSnapshotDetail();
        detail.setId(1L);

        // When
        Serializable pkVal = detail.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testFaultSnapshotDetailDefaultValues() {
        // Given
        FaultSnapshotDetail detail = new FaultSnapshotDetail();

        // When & Then
        assertNull(detail.getId());
        assertNull(detail.getSnapshotId());
        assertNull(detail.getEquipmentPartName());
        assertNull(detail.getEquipmentName());
        assertNull(detail.getSubPartName());
        assertNull(detail.getArea());
        assertNull(detail.getSensorId());
        assertNull(detail.getDataPointId());
        assertNull(detail.getAlarmConId());
        assertNull(detail.getSyncType());
        assertNull(detail.getCreateTime());
        assertNull(detail.getUpdateTime());
    }
}