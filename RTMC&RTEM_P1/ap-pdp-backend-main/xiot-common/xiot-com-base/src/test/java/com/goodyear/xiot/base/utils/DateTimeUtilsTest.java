package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

public class DateTimeUtilsTest {

    @Test
    @DisplayName("测试毫秒值转UTC时间字符串")
    public void testMillisToUtcStr() {
        // 准备测试数据
        long millis = 1607393520926L;
        String expected = "2020-12-08T02:12:00.926Z";

        // 执行测试
        String result = DateTimeUtils.millisToUtcStr(millis);

        // 验证结果
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("测试UTC时间字符串转毫秒值")
    public void testUtcStrToMillis() {
        // 准备测试数据
        String utcStr = "2020-12-08T02:12:00.926Z";
        long expected = 1607393520926L;

        // 执行测试
        Long result = DateTimeUtils.utcStrToMillis(utcStr);

        // 验证结果
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("测试LocalDateTime转UTC毫秒值")
    public void testUtcMillisOfLDT() {
        // 准备测试数据
        LocalDateTime ldt = LocalDateTime.of(2020, 12, 8, 2, 12, 0, 926000000);
        long expected = 1607393520926L;

        // 执行测试
        Long result = DateTimeUtils.utcMillisOfLDT(ldt);

        // 验证结果
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("测试UTC毫秒值转LocalDateTime")
    public void testLdtOfUtcMillis() {
        // 准备测试数据
        long millis = 1607393520926L;
        LocalDateTime expected = LocalDateTime.of(2020, 12, 8, 2, 12, 0, 926000000);

        // 执行测试
        LocalDateTime result = DateTimeUtils.ldtOfUtcMillis(millis);

        // 验证结果
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("测试根据时间间隔获取开始时间 - 小时")
    public void testGetStartTimeByTimespanHours() {
        // 准备测试数据
        LocalDateTime current = LocalDateTime.of(2020, 12, 8, 10, 0, 0);
        String timespan = "3h";
        LocalDateTime expected = LocalDateTime.of(2020, 12, 8, 7, 0, 0);

        // 执行测试
        LocalDateTime result = DateTimeUtils.getStartTimeByTimespan(current, timespan);

        // 验证结果
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("测试根据时间间隔获取开始时间 - 天")
    public void testGetStartTimeByTimespanDays() {
        // 准备测试数据
        LocalDateTime current = LocalDateTime.of(2020, 12, 8, 10, 0, 0);
        String timespan = "2d";
        LocalDateTime expected = LocalDateTime.of(2020, 12, 6, 10, 0, 0);

        // 执行测试
        LocalDateTime result = DateTimeUtils.getStartTimeByTimespan(current, timespan);

        // 验证结果
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("测试根据时间间隔获取开始时间 - 分钟")
    public void testGetStartTimeByTimespanMinutes() {
        // 准备测试数据
        LocalDateTime current = LocalDateTime.of(2020, 12, 8, 10, 30, 0);
        String timespan = "30m";
        LocalDateTime expected = LocalDateTime.of(2020, 12, 8, 10, 0, 0);

        // 执行测试
        LocalDateTime result = DateTimeUtils.getStartTimeByTimespan(current, timespan);

        // 验证结果
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("测试时间字符串补全")
    public void testTimeStrCompletion() {
        // 准备测试数据
        String dateTimeStr = "2021-04-01T12:00+08:00";
        String expected = "2021-04-01T12:00:00+08:00";

        // 执行测试
        String result = DateTimeUtils.timeStrCompletion(dateTimeStr);

        // 验证结果
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("测试无效的UTC时间字符串")
    public void testUtcStrToMillisWithInvalidInput() {
        // 准备测试数据
        String invalidUtcStr = "";

        // 执行测试并验证异常
        assertThrows(IllegalArgumentException.class, () -> {
            DateTimeUtils.utcStrToMillis(invalidUtcStr);
        });
    }

    @Test
    @DisplayName("测试无效的时间间隔格式")
    public void testGetStartTimeByTimespanWithInvalidFormat() {
        // 准备测试数据
        LocalDateTime current = LocalDateTime.now();
        String invalidTimespan = "3x"; // 无效的时间单位

        // 执行测试并验证异常
        assertThrows(IllegalArgumentException.class, () -> {
            DateTimeUtils.getStartTimeByTimespan(current, invalidTimespan);
        });
    }

    @Test
    @DisplayName("测试null毫秒值转UTC时间字符串")
    public void testMillisToUtcStrWithNullInput() {
        // 执行测试并验证异常
        assertThrows(IllegalArgumentException.class, () -> {
            DateTimeUtils.millisToUtcStr(null);
        });
    }
}