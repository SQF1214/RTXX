package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AlarmConfigurationTest {

    private AlarmConfiguration alarmConfiguration;

    @BeforeEach
    void setUp() {
        alarmConfiguration = new AlarmConfiguration();
    }

    @Test
    void testGetAndSetAlarmConId() {
        Long alarmConId = 1L;
        alarmConfiguration.setAlarmConId(alarmConId);
        assertEquals(alarmConId, alarmConfiguration.getAlarmConId());
    }

    @Test
    void testGetAndSetType() {
        String type = "011";
        alarmConfiguration.setType(type);
        assertEquals(type, alarmConfiguration.getType());
    }

    @Test
    void testGetAndSetName() {
        String name = "Test Alarm";
        alarmConfiguration.setName(name);
        assertEquals(name, alarmConfiguration.getName());
    }

    @Test
    void testGetAndSetDescription() {
        String description = "Test Description";
        alarmConfiguration.setDescription(description);
        assertEquals(description, alarmConfiguration.getDescription());
    }

    @Test
    void testGetAndSetLevel() {
        String level = "1";
        alarmConfiguration.setLevel(level);
        assertEquals(level, alarmConfiguration.getLevel());
    }

    @Test
    void testGetAndSetIsEnabled() {
        Boolean isEnabled = true;
        alarmConfiguration.setIsEnabled(isEnabled);
        assertEquals(isEnabled, alarmConfiguration.getIsEnabled());
    }

    @Test
    void testGetAndSetIsMultilevel() {
        Boolean isMultilevel = false;
        alarmConfiguration.setIsMultilevel(isMultilevel);
        assertEquals(isMultilevel, alarmConfiguration.getIsMultilevel());
    }

    @Test
    void testGetAndSetAlarmRecoveryTime() {
        String alarmRecoveryTime = "30";
        alarmConfiguration.setAlarmRecoveryTime(alarmRecoveryTime);
        assertEquals(alarmRecoveryTime, alarmConfiguration.getAlarmRecoveryTime());
    }

    @Test
    void testGetAndSetSubPartId() {
        String subPartId = "sub123";
        alarmConfiguration.setSubPartId(subPartId);
        assertEquals(subPartId, alarmConfiguration.getSubPartId());
    }

    @Test
    void testGetAndSetNoticeConfigurationId() {
        Long noticeConfigurationId = 2L;
        alarmConfiguration.setNoticeConfigurationId(noticeConfigurationId);
        assertEquals(noticeConfigurationId, alarmConfiguration.getNoticeConfigurationId());
    }

    @Test
    void testGetAndSetNoticeConfigurationName() {
        String noticeConfigurationName = "Notice Config";
        alarmConfiguration.setNoticeConfigurationName(noticeConfigurationName);
        assertEquals(noticeConfigurationName, alarmConfiguration.getNoticeConfigurationName());
    }

    @Test
    void testGetAndSetUpdateTime() {
        LocalDateTime updateTime = LocalDateTime.now();
        alarmConfiguration.setUpdateTime(updateTime);
        assertEquals(updateTime, alarmConfiguration.getUpdateTime());
    }

    @Test
    void testGetAndSetCreateTime() {
        LocalDateTime createTime = LocalDateTime.now();
        alarmConfiguration.setCreateTime(createTime);
        assertEquals(createTime, alarmConfiguration.getCreateTime());
    }

    @Test
    void testGetAndSetAlarmConfigurationDetailsList() {
        List<AlarmConfigurationDetails> detailsList = new ArrayList<>();
        AlarmConfigurationDetails detail = new AlarmConfigurationDetails();
        detail.setAlarmConId(1L);
        detailsList.add(detail);
        
        alarmConfiguration.setAlarmConfigurationDetailsList(detailsList);
        assertEquals(detailsList, alarmConfiguration.getAlarmConfigurationDetailsList());
    }

    @Test
    void testPkVal() {
        Long alarmConId = 3L;
        alarmConfiguration.setAlarmConId(alarmConId);
        assertEquals(alarmConId, alarmConfiguration.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmConfiguration config1 = new AlarmConfiguration();
        config1.setAlarmConId(1L);
        
        AlarmConfiguration config2 = new AlarmConfiguration();
        config2.setAlarmConId(1L);
        
        AlarmConfiguration config3 = new AlarmConfiguration();
        config3.setAlarmConId(2L);
        
        assertEquals(config1, config2);
        assertNotEquals(config1, config3);
        assertEquals(config1.hashCode(), config2.hashCode());
        assertNotEquals(config1.hashCode(), config3.hashCode());
    }

    @Test
    void testToString() {
        alarmConfiguration.setAlarmConId(1L);
        alarmConfiguration.setName("Test Alarm");
        assertNotNull(alarmConfiguration.toString());
        assertTrue(alarmConfiguration.toString().contains("AlarmConfiguration"));
    }
}