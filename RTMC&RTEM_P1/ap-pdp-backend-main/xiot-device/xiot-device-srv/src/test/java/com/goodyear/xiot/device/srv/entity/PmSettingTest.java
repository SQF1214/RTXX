package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.PmSetting;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PmSettingTest {

    @Test
    void testPmSettingGettersAndSetters() {
        // Given
        PmSetting setting = new PmSetting();
        Double pmNum = 2.5;
        LocalDate pmDate = LocalDate.now();
        LocalDateTime startTime = LocalDateTime.now();
        LocalDateTime endTime = startTime.plusHours(2);

        // When
        setting.setId(1L);
        setting.setPmNum(pmNum);
        setting.setPmDate(pmDate);
        setting.setStartTime(startTime);
        setting.setEndTime(endTime);

        // Then
        assertEquals(1L, setting.getId());
        assertEquals(pmNum, setting.getPmNum());
        assertEquals(pmDate, setting.getPmDate());
        assertEquals(startTime, setting.getStartTime());
        assertEquals(endTime, setting.getEndTime());
    }

    @Test
    void testPmSettingPkVal() {
        // Given
        PmSetting setting = new PmSetting();
        setting.setId(1L);

        // When
        Serializable pkVal = setting.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testPmSettingDefaultValues() {
        // Given
        PmSetting setting = new PmSetting();

        // When & Then
        assertNull(setting.getId());
        assertNull(setting.getPmNum());
        assertNull(setting.getPmDate());
        assertNull(setting.getStartTime());
        assertNull(setting.getEndTime());
    }
}