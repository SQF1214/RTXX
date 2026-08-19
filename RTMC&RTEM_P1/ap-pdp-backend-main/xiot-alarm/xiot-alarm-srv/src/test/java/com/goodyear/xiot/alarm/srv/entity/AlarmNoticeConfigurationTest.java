package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AlarmNoticeConfigurationTest {

    private AlarmNoticeConfiguration alarmNoticeConfiguration;

    @BeforeEach
    void setUp() {
        alarmNoticeConfiguration = new AlarmNoticeConfiguration();
    }

    @Test
    void testGetAndSetNoticeConfigurationId() {
        Long noticeConfigurationId = 1L;
        alarmNoticeConfiguration.setNoticeConfigurationId(noticeConfigurationId);
        assertEquals(noticeConfigurationId, alarmNoticeConfiguration.getNoticeConfigurationId());
    }

    @Test
    void testGetAndSetNoticeConfigurationType() {
        String noticeConfigurationType = "rtmc";
        alarmNoticeConfiguration.setNoticeConfigurationType(noticeConfigurationType);
        assertEquals(noticeConfigurationType, alarmNoticeConfiguration.getNoticeConfigurationType());
    }

    @Test
    void testGetAndSetNoticeConfigurationName() {
        String noticeConfigurationName = "Test Config";
        alarmNoticeConfiguration.setNoticeConfigurationName(noticeConfigurationName);
        assertEquals(noticeConfigurationName, alarmNoticeConfiguration.getNoticeConfigurationName());
    }

    @Test
    void testGetAndSetNoticeConfigurationDescription() {
        String noticeConfigurationDescription = "Test Description";
        alarmNoticeConfiguration.setNoticeConfigurationDescription(noticeConfigurationDescription);
        assertEquals(noticeConfigurationDescription, alarmNoticeConfiguration.getNoticeConfigurationDescription());
    }

    @Test
    void testGetAndSetUpdateTime() {
        LocalDateTime updateTime = LocalDateTime.now();
        alarmNoticeConfiguration.setUpdateTime(updateTime);
        assertEquals(updateTime, alarmNoticeConfiguration.getUpdateTime());
    }

    @Test
    void testGetAndSetCreateTime() {
        LocalDateTime createTime = LocalDateTime.now();
        alarmNoticeConfiguration.setCreateTime(createTime);
        assertEquals(createTime, alarmNoticeConfiguration.getCreateTime());
    }

    @Test
    void testPkVal() {
        Long noticeConfigurationId = 2L;
        alarmNoticeConfiguration.setNoticeConfigurationId(noticeConfigurationId);
        assertEquals(noticeConfigurationId, alarmNoticeConfiguration.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmNoticeConfiguration config1 = new AlarmNoticeConfiguration();
        config1.setNoticeConfigurationId(1L);
        
        AlarmNoticeConfiguration config2 = new AlarmNoticeConfiguration();
        config2.setNoticeConfigurationId(1L);
        
        AlarmNoticeConfiguration config3 = new AlarmNoticeConfiguration();
        config3.setNoticeConfigurationId(2L);
        
        assertEquals(config1, config2);
        assertNotEquals(config1, config3);
        assertEquals(config1.hashCode(), config2.hashCode());
        assertNotEquals(config1.hashCode(), config3.hashCode());
    }

    @Test
    void testToString() {
        alarmNoticeConfiguration.setNoticeConfigurationId(1L);
        alarmNoticeConfiguration.setNoticeConfigurationName("Test Config");
        assertNotNull(alarmNoticeConfiguration.toString());
        assertTrue(alarmNoticeConfiguration.toString().contains("AlarmNoticeConfiguration"));
    }
}