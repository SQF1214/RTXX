package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AlarmAudioFileTest {

    private AlarmAudioFile alarmAudioFile;

    @BeforeEach
    void setUp() {
        alarmAudioFile = new AlarmAudioFile();
    }

    @Test
    void testGetAndSetId() {
        Long id = 1L;
        alarmAudioFile.setId(id);
        assertEquals(id, alarmAudioFile.getId());
    }

    @Test
    void testGetAndSetAudioName() {
        String audioName = "Test Audio";
        alarmAudioFile.setAudioName(audioName);
        assertEquals(audioName, alarmAudioFile.getAudioName());
    }

    @Test
    void testGetAndSetFileName() {
        String fileName = "test.mp3";
        alarmAudioFile.setFileName(fileName);
        assertEquals(fileName, alarmAudioFile.getFileName());
    }

    @Test
    void testGetAndSetFileUrl() {
        String fileUrl = "http://example.com/test.mp3";
        alarmAudioFile.setFileUrl(fileUrl);
        assertEquals(fileUrl, alarmAudioFile.getFileUrl());
    }

    @Test
    void testGetAndSetIsEnable() {
        String isEnable = "1";
        alarmAudioFile.setIsEnable(isEnable);
        assertEquals(isEnable, alarmAudioFile.getIsEnable());
    }

    @Test
    void testGetAndSetCreateTime() {
        LocalDateTime createTime = LocalDateTime.now();
        alarmAudioFile.setCreateTime(createTime);
        assertEquals(createTime, alarmAudioFile.getCreateTime());
    }

    @Test
    void testGetAndSetUpdateTime() {
        LocalDateTime updateTime = LocalDateTime.now();
        alarmAudioFile.setUpdateTime(updateTime);
        assertEquals(updateTime, alarmAudioFile.getUpdateTime());
    }

    @Test
    void testGetAndSetUserId() {
        Long userId = 123L;
        alarmAudioFile.setUserId(userId);
        assertEquals(userId, alarmAudioFile.getUserId());
    }

    @Test
    void testGetAndSetUserName() {
        String userName = "testuser";
        alarmAudioFile.setUserName(userName);
        assertEquals(userName, alarmAudioFile.getUserName());
    }

    @Test
    void testPkVal() {
        Long id = 2L;
        alarmAudioFile.setId(id);
        assertEquals(id, alarmAudioFile.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmAudioFile audioFile1 = new AlarmAudioFile();
        audioFile1.setId(1L);
        
        AlarmAudioFile audioFile2 = new AlarmAudioFile();
        audioFile2.setId(1L);
        
        AlarmAudioFile audioFile3 = new AlarmAudioFile();
        audioFile3.setId(2L);
        
        assertEquals(audioFile1, audioFile2);
        assertNotEquals(audioFile1, audioFile3);
        assertEquals(audioFile1.hashCode(), audioFile2.hashCode());
        assertNotEquals(audioFile1.hashCode(), audioFile3.hashCode());
    }

    @Test
    void testToString() {
        alarmAudioFile.setId(1L);
        alarmAudioFile.setAudioName("Test Audio");
        assertNotNull(alarmAudioFile.toString());
        assertTrue(alarmAudioFile.toString().contains("AlarmAudioFile"));
    }
}