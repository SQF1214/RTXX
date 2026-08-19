package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class FaultSnapshotTest {

    @Test
    void testFaultSnapshotGettersAndSetters() {
        // Given
        FaultSnapshot snapshot = new FaultSnapshot();
        Date startTime = new Date();
        Date endTime = new Date(startTime.getTime() + 3600000); // 1 hour later
        Date createTime = new Date();
        Date updateTime = new Date();

        // When
        snapshot.setId(1L);
        snapshot.setAlarmLogId(100L);
        snapshot.setSnapshotName("Test Snapshot");
        snapshot.setSnapshotType(1);
        snapshot.setSubPartName("Sub Part");
        snapshot.setEquipmentName("Equipment");
        snapshot.setStartTime(startTime);
        snapshot.setEndTime(endTime);
        snapshot.setRemark("Test remark");
        snapshot.setCreateTime(createTime);
        snapshot.setUpdateTime(updateTime);
        snapshot.setSyncType("0");

        // Then
        assertEquals(1L, snapshot.getId());
        assertEquals(100L, snapshot.getAlarmLogId());
        assertEquals("Test Snapshot", snapshot.getSnapshotName());
        assertEquals(1, snapshot.getSnapshotType());
        assertEquals("Sub Part", snapshot.getSubPartName());
        assertEquals("Equipment", snapshot.getEquipmentName());
        assertEquals(startTime, snapshot.getStartTime());
        assertEquals(endTime, snapshot.getEndTime());
        assertEquals("Test remark", snapshot.getRemark());
        assertEquals(createTime, snapshot.getCreateTime());
        assertEquals(updateTime, snapshot.getUpdateTime());
        assertEquals("0", snapshot.getSyncType());
    }

    @Test
    void testFaultSnapshotPkVal() {
        // Given
        FaultSnapshot snapshot = new FaultSnapshot();
        snapshot.setId(1L);

        // When
        Serializable pkVal = snapshot.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testFaultSnapshotDefaultValues() {
        // Given
        FaultSnapshot snapshot = new FaultSnapshot();

        // When & Then
        assertNull(snapshot.getId());
        assertNull(snapshot.getAlarmLogId());
        assertNull(snapshot.getSnapshotName());
        assertNull(snapshot.getSnapshotType());
        assertNull(snapshot.getSubPartName());
        assertNull(snapshot.getEquipmentName());
        assertNull(snapshot.getStartTime());
        assertNull(snapshot.getEndTime());
        assertNull(snapshot.getRemark());
        assertNull(snapshot.getCreateTime());
        assertNull(snapshot.getUpdateTime());
        assertNull(snapshot.getSyncType());
    }
}