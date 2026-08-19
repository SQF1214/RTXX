package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AlarmLogDetailsTest {

    private AlarmLogDetails alarmLogDetails;

    @BeforeEach
    void setUp() {
        alarmLogDetails = new AlarmLogDetails();
    }

    @Test
    void testGetAndSetId() {
        Long id = 1L;
        alarmLogDetails.setId(id);
        assertEquals(id, alarmLogDetails.getId());
    }

    @Test
    void testGetAndSetAlarmLogId() {
        Long alarmLogId = 2L;
        alarmLogDetails.setAlarmLogId(alarmLogId);
        assertEquals(alarmLogId, alarmLogDetails.getAlarmLogId());
    }

    @Test
    void testGetAndSetOperate() {
        String operate = "1";
        alarmLogDetails.setOperate(operate);
        assertEquals(operate, alarmLogDetails.getOperate());
    }

    @Test
    void testGetAndSetProcess() {
        Integer process = 50;
        alarmLogDetails.setProcess(process);
        assertEquals(process, alarmLogDetails.getProcess());
    }

    @Test
    void testGetAndSetUserId() {
        Long userId = 123L;
        alarmLogDetails.setUserId(userId);
        assertEquals(userId, alarmLogDetails.getUserId());
    }

    @Test
    void testGetAndSetUserName() {
        String userName = "testuser";
        alarmLogDetails.setUserName(userName);
        assertEquals(userName, alarmLogDetails.getUserName());
    }

    @Test
    void testGetAndSetDescription() {
        String description = "Test description";
        alarmLogDetails.setDescription(description);
        assertEquals(description, alarmLogDetails.getDescription());
    }

    @Test
    void testGetAndSetPictureUrl() {
        String pictureUrl = "http://example.com/image.jpg";
        alarmLogDetails.setPictureUrl(pictureUrl);
        assertEquals(pictureUrl, alarmLogDetails.getPictureUrl());
    }

    @Test
    void testGetAndSetUpdateTime() {
        LocalDateTime updateTime = LocalDateTime.now();
        alarmLogDetails.setUpdateTime(updateTime);
        assertEquals(updateTime, alarmLogDetails.getUpdateTime());
    }

    @Test
    void testGetAndSetCreateTime() {
        LocalDateTime createTime = LocalDateTime.now();
        alarmLogDetails.setCreateTime(createTime);
        assertEquals(createTime, alarmLogDetails.getCreateTime());
    }

    @Test
    void testGetAndSetDurationSeconds() {
        Long durationSeconds = 3600L;
        alarmLogDetails.setDurationSeconds(durationSeconds);
        assertEquals(durationSeconds, alarmLogDetails.getDurationSeconds());
    }

    @Test
    void testGetAndSetDuration() {
        String duration = "1小时";
        alarmLogDetails.setDuration(duration);
        assertEquals(duration, alarmLogDetails.getDuration());
    }

    @Test
    void testGetAndSetFailureModeId() {
        Long failureModeId = 5L;
        alarmLogDetails.setFailureModeId(failureModeId);
        assertEquals(failureModeId, alarmLogDetails.getFailureModeId());
    }

    @Test
    void testGetAndSetFailureModeName() {
        String failureModeName = "Failure Mode Name";
        alarmLogDetails.setFailureModeName(failureModeName);
        assertEquals(failureModeName, alarmLogDetails.getFailureModeName());
    }

    @Test
    void testGetAndSetPictureUrlList() {
        List<Map<String, String>> pictureUrlList = new ArrayList<>();
        Map<String, String> pictureMap = new HashMap<>();
        pictureMap.put("url", "http://example.com/image1.jpg");
        pictureUrlList.add(pictureMap);
        
        alarmLogDetails.setPictureUrlList(pictureUrlList);
        assertEquals(pictureUrlList, alarmLogDetails.getPictureUrlList());
    }

    @Test
    void testPkVal() {
        Long id = 3L;
        alarmLogDetails.setId(id);
        assertEquals(id, alarmLogDetails.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmLogDetails details1 = new AlarmLogDetails();
        details1.setId(1L);
        
        AlarmLogDetails details2 = new AlarmLogDetails();
        details2.setId(1L);
        
        AlarmLogDetails details3 = new AlarmLogDetails();
        details3.setId(2L);
        
        assertEquals(details1, details2);
        assertNotEquals(details1, details3);
        assertEquals(details1.hashCode(), details2.hashCode());
        assertNotEquals(details1.hashCode(), details3.hashCode());
    }

    @Test
    void testToString() {
        alarmLogDetails.setId(1L);
        alarmLogDetails.setOperate("1");
        assertNotNull(alarmLogDetails.toString());
        assertTrue(alarmLogDetails.toString().contains("AlarmLogDetails"));
    }
}