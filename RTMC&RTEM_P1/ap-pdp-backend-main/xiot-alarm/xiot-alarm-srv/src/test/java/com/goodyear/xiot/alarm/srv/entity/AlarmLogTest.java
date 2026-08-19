package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AlarmLogTest {

    private AlarmLog alarmLog;

    @BeforeEach
    void setUp() {
        alarmLog = new AlarmLog();
    }

    @Test
    void testGetAndSetAlarmLogId() {
        Long alarmLogId = 1L;
        alarmLog.setAlarmLogId(alarmLogId);
        assertEquals(alarmLogId, alarmLog.getAlarmLogId());
    }

    @Test
    void testGetAndSetAlarmConId() {
        Long alarmConId = 2L;
        alarmLog.setAlarmConId(alarmConId);
        assertEquals(alarmConId, alarmLog.getAlarmConId());
    }

    @Test
    void testGetAndSetLevel() {
        String level = "1";
        alarmLog.setLevel(level);
        assertEquals(level, alarmLog.getLevel());
    }

    @Test
    void testGetAndSetStatus() {
        String status = "2";
        alarmLog.setStatus(status);
        assertEquals(status, alarmLog.getStatus());
    }

    @Test
    void testGetAndSetAlarmData() {
        String alarmData = "test data";
        alarmLog.setAlarmData(alarmData);
        assertEquals(alarmData, alarmLog.getAlarmData());
    }

    @Test
    void testGetAndSetFailureModeId() {
        Long failureModeId = 3L;
        alarmLog.setFailureModeId(failureModeId);
        assertEquals(failureModeId, alarmLog.getFailureModeId());
    }

    @Test
    void testGetAndSetUserId() {
        Long userId = 4L;
        alarmLog.setUserId(userId);
        assertEquals(userId, alarmLog.getUserId());
    }

    @Test
    void testGetAndSetUserName() {
        String userName = "testUser";
        alarmLog.setUserName(userName);
        assertEquals(userName, alarmLog.getUserName());
    }

    @Test
    void testGetAndSetAlarmName() {
        String alarmName = "testAlarm";
        alarmLog.setAlarmName(alarmName);
        assertEquals(alarmName, alarmLog.getAlarmName());
    }

    @Test
    void testGetAndSetArea() {
        String area = "testArea";
        alarmLog.setArea(area);
        assertEquals(area, alarmLog.getArea());
    }

    @Test
    void testGetAndSetEquipmentName() {
        String equipmentName = "testEquipment";
        alarmLog.setEquipmentName(equipmentName);
        assertEquals(equipmentName, alarmLog.getEquipmentName());
    }

    @Test
    void testGetAndSetEquipmentPartName() {
        String equipmentPartName = "testPart";
        alarmLog.setEquipmentPartName(equipmentPartName);
        assertEquals(equipmentPartName, alarmLog.getEquipmentPartName());
    }

    @Test
    void testGetAndSetSubPartName() {
        String subPartName = "testSubPart";
        alarmLog.setSubPartName(subPartName);
        assertEquals(subPartName, alarmLog.getSubPartName());
    }

    @Test
    void testGetAndSetSubPartId() {
        String subPartId = "5";
        alarmLog.setSubPartId(subPartId);
        assertEquals(subPartId, alarmLog.getSubPartId());
    }

    @Test
    void testGetAndSetPictureUrl() {
        String pictureUrl = "http://test.com/image.jpg";
        alarmLog.setPictureUrl(pictureUrl);
        assertEquals(pictureUrl, alarmLog.getPictureUrl());
    }

    @Test
    void testGetAndSetDescription() {
        String description = "test description";
        alarmLog.setDescription(description);
        assertEquals(description, alarmLog.getDescription());
    }

    @Test
    void testGetAndSetDuration() {
        String duration = "10:30:00";
        alarmLog.setDuration(duration);
        assertEquals(duration, alarmLog.getDuration());
    }

    @Test
    void testGetAndSetUpdateTime() {
        LocalDateTime updateTime = LocalDateTime.now();
        alarmLog.setUpdateTime(updateTime);
        assertEquals(updateTime, alarmLog.getUpdateTime());
    }

    @Test
    void testGetAndSetCreateTime() {
        LocalDateTime createTime = LocalDateTime.now();
        alarmLog.setCreateTime(createTime);
        assertEquals(createTime, alarmLog.getCreateTime());
    }

    @Test
    void testGetAndSetRecoveryTime() {
        LocalDateTime recoveryTime = LocalDateTime.now();
        alarmLog.setRecoveryTime(recoveryTime);
        assertEquals(recoveryTime, alarmLog.getRecoveryTime());
    }

    @Test
    void testPkVal() {
        Long alarmLogId = 6L;
        alarmLog.setAlarmLogId(alarmLogId);
        assertEquals(alarmLogId, alarmLog.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmLog alarmLog1 = new AlarmLog();
        alarmLog1.setAlarmLogId(1L);
        
        AlarmLog alarmLog2 = new AlarmLog();
        alarmLog2.setAlarmLogId(1L);
        
        AlarmLog alarmLog3 = new AlarmLog();
        alarmLog3.setAlarmLogId(2L);
        
        assertEquals(alarmLog1, alarmLog2);
        assertNotEquals(alarmLog1, alarmLog3);
        assertEquals(alarmLog1.hashCode(), alarmLog2.hashCode());
        assertNotEquals(alarmLog1.hashCode(), alarmLog3.hashCode());
    }

    @Test
    void testToString() {
        alarmLog.setAlarmLogId(1L);
        assertNotNull(alarmLog.toString());
        assertTrue(alarmLog.toString().contains("AlarmLog"));
    }
}