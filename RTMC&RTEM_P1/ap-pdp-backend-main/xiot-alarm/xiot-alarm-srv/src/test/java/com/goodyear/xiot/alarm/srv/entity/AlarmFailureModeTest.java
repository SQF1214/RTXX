package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AlarmFailureModeTest {

    private AlarmFailureMode alarmFailureMode;

    @BeforeEach
    void setUp() {
        alarmFailureMode = new AlarmFailureMode();
    }

    @Test
    void testGetAndSetFailureModeId() {
        Long failureModeId = 1L;
        alarmFailureMode.setFailureModeId(failureModeId);
        assertEquals(failureModeId, alarmFailureMode.getFailureModeId());
    }

    @Test
    void testGetAndSetFailureModeName() {
        String failureModeName = "Failure Mode 1";
        alarmFailureMode.setFailureModeName(failureModeName);
        assertEquals(failureModeName, alarmFailureMode.getFailureModeName());
    }

    @Test
    void testGetAndSetSensorType() {
        String sensorType = "Temperature";
        alarmFailureMode.setSensorType(sensorType);
        assertEquals(sensorType, alarmFailureMode.getSensorType());
    }

    @Test
    void testGetAndSetFailureModeDescription() {
        String failureModeDescription = "High temperature failure";
        alarmFailureMode.setFailureModeDescription(failureModeDescription);
        assertEquals(failureModeDescription, alarmFailureMode.getFailureModeDescription());
    }

    @Test
    void testGetAndSetRepairMethod() {
        String repairMethod = "Replace sensor";
        alarmFailureMode.setRepairMethod(repairMethod);
        assertEquals(repairMethod, alarmFailureMode.getRepairMethod());
    }

    @Test
    void testGetAndSetIsDeleted() {
        Integer isDeleted = 0;
        alarmFailureMode.setIsDeleted(isDeleted);
        assertEquals(isDeleted, alarmFailureMode.getIsDeleted());
    }

    @Test
    void testGetAndSetUserId() {
        Long userId = 123L;
        alarmFailureMode.setUserId(userId);
        assertEquals(userId, alarmFailureMode.getUserId());
    }

    @Test
    void testGetAndSetCreateTime() {
        LocalDateTime createTime = LocalDateTime.now();
        alarmFailureMode.setCreateTime(createTime);
        assertEquals(createTime, alarmFailureMode.getCreateTime());
    }

    @Test
    void testGetAndSetUpdateTime() {
        LocalDateTime updateTime = LocalDateTime.now();
        alarmFailureMode.setUpdateTime(updateTime);
        assertEquals(updateTime, alarmFailureMode.getUpdateTime());
    }

    @Test
    void testGetAndSetSapFunctionalLocation() {
        String sapFunctionalLocation = "SAP123";
        alarmFailureMode.setSapFunctionalLocation(sapFunctionalLocation);
        assertEquals(sapFunctionalLocation, alarmFailureMode.getSapFunctionalLocation());
    }

    @Test
    void testGetAndSetSubPartName() {
        String subPartName = "Sub Part 1";
        alarmFailureMode.setSubPartName(subPartName);
        assertEquals(subPartName, alarmFailureMode.getSubPartName());
    }

    @Test
    void testPkVal() {
        Long failureModeId = 2L;
        alarmFailureMode.setFailureModeId(failureModeId);
        assertEquals(failureModeId, alarmFailureMode.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmFailureMode mode1 = new AlarmFailureMode();
        mode1.setFailureModeId(1L);
        
        AlarmFailureMode mode2 = new AlarmFailureMode();
        mode2.setFailureModeId(1L);
        
        AlarmFailureMode mode3 = new AlarmFailureMode();
        mode3.setFailureModeId(2L);
        
        assertEquals(mode1, mode2);
        assertNotEquals(mode1, mode3);
        assertEquals(mode1.hashCode(), mode2.hashCode());
        assertNotEquals(mode1.hashCode(), mode3.hashCode());
    }

    @Test
    void testToString() {
        alarmFailureMode.setFailureModeId(1L);
        alarmFailureMode.setFailureModeName("Test Mode");
        assertNotNull(alarmFailureMode.toString());
        assertTrue(alarmFailureMode.toString().contains("AlarmFailureMode"));
    }
}