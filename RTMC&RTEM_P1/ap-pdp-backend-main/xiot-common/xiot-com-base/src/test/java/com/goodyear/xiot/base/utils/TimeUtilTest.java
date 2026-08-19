package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;

import javax.ws.rs.HEAD;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.*;

class TimeUtilTest {

    @Test
    void testGetTimeZone() {
        String timeZone = TimeUtil.getTimeZone();
        assertNotNull(timeZone);
        assertTrue(timeZone.matches("-?\\d+")); // 应该是数字字符串（可能带负号）
    }

    @Test
    void testFormatWithNullFormatter() {
        LocalDateTime dateTime = LocalDateTime.of(2023, 1, 1, 12, 0, 0);
        String formatted = TimeUtil.format(dateTime, null);
        assertEquals("2023-01-01 12:00:00", formatted);
    }

    @Test
    void testFormatWithCustomFormatter() {
        LocalDateTime dateTime = LocalDateTime.of(2023, 1, 1, 12, 0, 0);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm");
        String formatted = TimeUtil.format(dateTime, formatter);
        assertEquals("2023/01/01 12:00", formatted);
    }

    @Test
    void testFormatWithNullDateTime() {
        String formatted = TimeUtil.format(null, null);
        assertNull(formatted);
    }

    @Test
    void testFormatDurationWithSameTime() {
        LocalDateTime time = LocalDateTime.of(2023, 1, 1, 12, 0, 0);
        String duration = TimeUtil.formatDuration(time, time);
        assertEquals("0分钟", duration);
    }

    @Test
    void testFormatDurationWithNegativeDuration() {
        LocalDateTime startTime = LocalDateTime.of(2023, 1, 1, 12, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2023, 1, 1, 11, 0, 0);
        String duration = TimeUtil.formatDuration(startTime, endTime);
        assertEquals("N/A", duration);
    }

    @Test
    void testFormatDurationWithMinutesOnly() {
        LocalDateTime startTime = LocalDateTime.of(2023, 1, 1, 12, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2023, 1, 1, 12, 30, 0);
        String duration = TimeUtil.formatDuration(startTime, endTime);
        assertEquals("30分钟", duration);
    }

    @Test
    void testFormatDurationWithHoursAndMinutes() {
        LocalDateTime startTime = LocalDateTime.of(2023, 1, 1, 12, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2023, 1, 1, 14, 30, 0);
        String duration = TimeUtil.formatDuration(startTime, endTime);
        assertEquals("2小时30分钟", duration);
    }

    @Test
    void testFormatDurationWithDaysHoursAndMinutes() {
        LocalDateTime startTime = LocalDateTime.of(2023, 1, 1, 12, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2023, 1, 3, 14, 30, 0);
        String duration = TimeUtil.formatDuration(startTime, endTime);
        assertEquals("2天2小时30分钟", duration);
    }

    @Test
    void testFormatDurationWithLessThanOneMinute() {
        LocalDateTime startTime = LocalDateTime.of(2023, 1, 1, 12, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2023, 1, 1, 12, 0, 30);
        String duration = TimeUtil.formatDuration(startTime, endTime);
        assertEquals("1分钟", duration);
    }
}