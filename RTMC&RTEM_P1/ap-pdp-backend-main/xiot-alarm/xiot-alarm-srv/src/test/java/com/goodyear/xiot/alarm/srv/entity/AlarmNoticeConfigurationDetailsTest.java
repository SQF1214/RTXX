package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AlarmNoticeConfigurationDetailsTest {

    private AlarmNoticeConfigurationDetails alarmNoticeConfigurationDetails;

    @BeforeEach
    void setUp() {
        alarmNoticeConfigurationDetails = new AlarmNoticeConfigurationDetails();
    }

    @Test
    void testGetAndSetNoticeConfigurationDetailsId() {
        Long noticeConfigurationDetailsId = 1L;
        alarmNoticeConfigurationDetails.setNoticeConfigurationDetailsId(noticeConfigurationDetailsId);
        assertEquals(noticeConfigurationDetailsId, alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsId());
    }

    @Test
    void testGetAndSetNoticeConfigurationId() {
        Long noticeConfigurationId = 2L;
        alarmNoticeConfigurationDetails.setNoticeConfigurationId(noticeConfigurationId);
        assertEquals(noticeConfigurationId, alarmNoticeConfigurationDetails.getNoticeConfigurationId());
    }

    @Test
    void testGetAndSetNoticeConfigurationDetailsName() {
        String noticeConfigurationDetailsName = "Test Detail";
        alarmNoticeConfigurationDetails.setNoticeConfigurationDetailsName(noticeConfigurationDetailsName);
        assertEquals(noticeConfigurationDetailsName, alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsName());
    }

    @Test
    void testGetAndSetNoticeConfigurationDetailsLevel() {
        String noticeConfigurationDetailsLevel = "1";
        alarmNoticeConfigurationDetails.setNoticeConfigurationDetailsLevel(noticeConfigurationDetailsLevel);
        assertEquals(noticeConfigurationDetailsLevel, alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsLevel());
    }

    @Test
    void testGetAndSetNoticeConfigurationDetailsDuration() {
        Integer noticeConfigurationDetailsDuration = 30;
        alarmNoticeConfigurationDetails.setNoticeConfigurationDetailsDuration(noticeConfigurationDetailsDuration);
        assertEquals(noticeConfigurationDetailsDuration, alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsDuration());
    }

    @Test
    void testGetAndSetNoticeConfigurationDetailsRoles() {
        String noticeConfigurationDetailsRoles = "admin,user";
        alarmNoticeConfigurationDetails.setNoticeConfigurationDetailsRoles(noticeConfigurationDetailsRoles);
        assertEquals(noticeConfigurationDetailsRoles, alarmNoticeConfigurationDetails.getNoticeConfigurationDetailsRoles());
    }

    @Test
    void testGetAndSetUpdateTime() {
        LocalDateTime updateTime = LocalDateTime.now();
        alarmNoticeConfigurationDetails.setUpdateTime(updateTime);
        assertEquals(updateTime, alarmNoticeConfigurationDetails.getUpdateTime());
    }

    @Test
    void testGetAndSetCreateTime() {
        LocalDateTime createTime = LocalDateTime.now();
        alarmNoticeConfigurationDetails.setCreateTime(createTime);
        assertEquals(createTime, alarmNoticeConfigurationDetails.getCreateTime());
    }

    @Test
    void testPkVal() {
        Long noticeConfigurationDetailsId = 3L;
        alarmNoticeConfigurationDetails.setNoticeConfigurationDetailsId(noticeConfigurationDetailsId);
        assertEquals(noticeConfigurationDetailsId, alarmNoticeConfigurationDetails.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmNoticeConfigurationDetails details1 = new AlarmNoticeConfigurationDetails();
        details1.setNoticeConfigurationDetailsId(1L);
        
        AlarmNoticeConfigurationDetails details2 = new AlarmNoticeConfigurationDetails();
        details2.setNoticeConfigurationDetailsId(1L);
        
        AlarmNoticeConfigurationDetails details3 = new AlarmNoticeConfigurationDetails();
        details3.setNoticeConfigurationDetailsId(2L);
        
        assertEquals(details1, details2);
        assertNotEquals(details1, details3);
        assertEquals(details1.hashCode(), details2.hashCode());
        assertNotEquals(details1.hashCode(), details3.hashCode());
    }

    @Test
    void testToString() {
        alarmNoticeConfigurationDetails.setNoticeConfigurationDetailsId(1L);
        alarmNoticeConfigurationDetails.setNoticeConfigurationDetailsName("Test Detail");
        assertNotNull(alarmNoticeConfigurationDetails.toString());
        assertTrue(alarmNoticeConfigurationDetails.toString().contains("AlarmNoticeConfigurationDetails"));
    }
}