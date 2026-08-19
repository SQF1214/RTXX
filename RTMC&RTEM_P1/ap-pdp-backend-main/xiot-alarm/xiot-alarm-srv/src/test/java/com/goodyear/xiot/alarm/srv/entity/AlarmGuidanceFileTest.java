package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AlarmGuidanceFileTest {

    private AlarmGuidanceFile alarmGuidanceFile;

    @BeforeEach
    void setUp() {
        alarmGuidanceFile = new AlarmGuidanceFile();
    }

    @Test
    void testGetAndSetId() {
        Long id = 1L;
        alarmGuidanceFile.setId(id);
        assertEquals(id, alarmGuidanceFile.getId());
    }

    @Test
    void testGetAndSetFailureModeId() {
        Long failureModeId = 2L;
        alarmGuidanceFile.setFailureModeId(failureModeId);
        assertEquals(failureModeId, alarmGuidanceFile.getFailureModeId());
    }

    @Test
    void testGetAndSetSensorType() {
        String sensorType = "Temperature";
        alarmGuidanceFile.setSensorType(sensorType);
        assertEquals(sensorType, alarmGuidanceFile.getSensorType());
    }

    @Test
    void testGetAndSetFileName() {
        String fileName = "guide.pdf";
        alarmGuidanceFile.setFileName(fileName);
        assertEquals(fileName, alarmGuidanceFile.getFileName());
    }

    @Test
    void testGetAndSetFileUrl() {
        String fileUrl = "http://example.com/guide.pdf";
        alarmGuidanceFile.setFileUrl(fileUrl);
        assertEquals(fileUrl, alarmGuidanceFile.getFileUrl());
    }

    @Test
    void testGetAndSetType() {
        String type = "1";
        alarmGuidanceFile.setType(type);
        assertEquals(type, alarmGuidanceFile.getType());
    }

    @Test
    void testGetAndSetCreateTime() {
        LocalDateTime createTime = LocalDateTime.now();
        alarmGuidanceFile.setCreateTime(createTime);
        assertEquals(createTime, alarmGuidanceFile.getCreateTime());
    }

    @Test
    void testGetAndSetUpdateTime() {
        LocalDateTime updateTime = LocalDateTime.now();
        alarmGuidanceFile.setUpdateTime(updateTime);
        assertEquals(updateTime, alarmGuidanceFile.getUpdateTime());
    }

    @Test
    void testGetAndSetIsDeleted() {
        String isDeleted = "0";
        alarmGuidanceFile.setIsDeleted(isDeleted);
        assertEquals(isDeleted, alarmGuidanceFile.getIsDeleted());
    }

    @Test
    void testGetAndSetUserId() {
        Long userId = 123L;
        alarmGuidanceFile.setUserId(userId);
        assertEquals(userId, alarmGuidanceFile.getUserId());
    }

    @Test
    void testGetAndSetSapFunctionalLocation() {
        String sapFunctionalLocation = "SAP123";
        alarmGuidanceFile.setSapFunctionalLocation(sapFunctionalLocation);
        assertEquals(sapFunctionalLocation, alarmGuidanceFile.getSapFunctionalLocation());
    }

    @Test
    void testGetAndSetSubPartName() {
        String subPartName = "Sub Part 1";
        alarmGuidanceFile.setSubPartName(subPartName);
        assertEquals(subPartName, alarmGuidanceFile.getSubPartName());
    }

    @Test
    void testGetAndSetFailureModeName() {
        String failureModeName = "Failure Mode 1";
        alarmGuidanceFile.setFailureModeName(failureModeName);
        assertEquals(failureModeName, alarmGuidanceFile.getFailureModeName());
    }

    @Test
    void testPkVal() {
        Long id = 3L;
        alarmGuidanceFile.setId(id);
        assertEquals(id, alarmGuidanceFile.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmGuidanceFile file1 = new AlarmGuidanceFile();
        file1.setId(1L);
        
        AlarmGuidanceFile file2 = new AlarmGuidanceFile();
        file2.setId(1L);
        
        AlarmGuidanceFile file3 = new AlarmGuidanceFile();
        file3.setId(2L);
        
        assertEquals(file1, file2);
        assertNotEquals(file1, file3);
        assertEquals(file1.hashCode(), file2.hashCode());
        assertNotEquals(file1.hashCode(), file3.hashCode());
    }

    @Test
    void testToString() {
        alarmGuidanceFile.setId(1L);
        alarmGuidanceFile.setFileName("guide.pdf");
        assertNotNull(alarmGuidanceFile.toString());
        assertTrue(alarmGuidanceFile.toString().contains("AlarmGuidanceFile"));
    }
}