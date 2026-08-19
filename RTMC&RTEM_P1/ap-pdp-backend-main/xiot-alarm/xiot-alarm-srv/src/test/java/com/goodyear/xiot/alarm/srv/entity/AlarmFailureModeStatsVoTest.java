package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AlarmFailureModeStatsVoTest {

    private AlarmFailureModeStatsVo alarmFailureModeStatsVo;

    @BeforeEach
    void setUp() {
        alarmFailureModeStatsVo = new AlarmFailureModeStatsVo();
    }

    @Test
    void testGetAndSetFailureModeId() {
        Long failureModeId = 1L;
        alarmFailureModeStatsVo.setFailureModeId(failureModeId);
        assertEquals(failureModeId, alarmFailureModeStatsVo.getFailureModeId());
    }

    @Test
    void testGetAndSetFailureModeName() {
        String failureModeName = "Failure Mode 1";
        alarmFailureModeStatsVo.setFailureModeName(failureModeName);
        assertEquals(failureModeName, alarmFailureModeStatsVo.getFailureModeName());
    }

    @Test
    void testGetAndSetFailureCount() {
        Integer failureCount = 10;
        alarmFailureModeStatsVo.setFailureCount(failureCount);
        assertEquals(failureCount, alarmFailureModeStatsVo.getFailureCount());
    }

    @Test
    void testGetAndSetTotalFailureCount() {
        Integer totalFailureCount = 100;
        alarmFailureModeStatsVo.setTotalFailureCount(totalFailureCount);
        assertEquals(totalFailureCount, alarmFailureModeStatsVo.getTotalFailureCount());
    }

    @Test
    void testGetAndSetFailurePercent() {
        Double failurePercent = 10.0;
        alarmFailureModeStatsVo.setFailurePercent(failurePercent);
        assertEquals(failurePercent, alarmFailureModeStatsVo.getFailurePercent());
    }

    @Test
    void testGetAndSetFailureModeDescription() {
        String failureModeDescription = "High temperature failure";
        alarmFailureModeStatsVo.setFailureModeDescription(failureModeDescription);
        assertEquals(failureModeDescription, alarmFailureModeStatsVo.getFailureModeDescription());
    }

    @Test
    void testGetAndSetSensorType() {
        String sensorType = "Temperature";
        alarmFailureModeStatsVo.setSensorType(sensorType);
        assertEquals(sensorType, alarmFailureModeStatsVo.getSensorType());
    }

    @Test
    void testGetAndSetRepairMethod() {
        String repairMethod = "Replace sensor";
        alarmFailureModeStatsVo.setRepairMethod(repairMethod);
        assertEquals(repairMethod, alarmFailureModeStatsVo.getRepairMethod());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmFailureModeStatsVo vo1 = new AlarmFailureModeStatsVo();
        vo1.setFailureModeId(1L);
        
        AlarmFailureModeStatsVo vo2 = new AlarmFailureModeStatsVo();
        vo2.setFailureModeId(1L);
        
        AlarmFailureModeStatsVo vo3 = new AlarmFailureModeStatsVo();
        vo3.setFailureModeId(2L);
        
        assertEquals(vo1, vo2);
        assertNotEquals(vo1, vo3);
        assertEquals(vo1.hashCode(), vo2.hashCode());
        assertNotEquals(vo1.hashCode(), vo3.hashCode());
    }

    @Test
    void testToString() {
        alarmFailureModeStatsVo.setFailureModeId(1L);
        alarmFailureModeStatsVo.setFailureModeName("Test Mode");
        assertNotNull(alarmFailureModeStatsVo.toString());
        assertTrue(alarmFailureModeStatsVo.toString().contains("AlarmFailureModeStatsVo"));
    }
}