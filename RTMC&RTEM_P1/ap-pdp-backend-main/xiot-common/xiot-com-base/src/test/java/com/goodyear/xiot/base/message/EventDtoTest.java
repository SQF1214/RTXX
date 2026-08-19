package com.goodyear.xiot.base.message;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventDtoTest {

    @Test
    void testGetAndSetEventId() {
        // 准备测试数据
        EventDto eventDto = new EventDto();
        Long eventId = 12345L;

        // 执行测试
        eventDto.setEventId(eventId);

        // 验证结果
        assertEquals(eventId, eventDto.getEventId());
    }

    @Test
    void testGetAndSetStrategyId() {
        // 准备测试数据
        EventDto eventDto = new EventDto();
        String strategyId = "strategy_001";

        // 执行测试
        eventDto.setStrategyId(strategyId);

        // 验证结果
        assertEquals(strategyId, eventDto.getStrategyId());
    }

    @Test
    void testGetAndSetStrategyVersion() {
        // 准备测试数据
        EventDto eventDto = new EventDto();
        String strategyVersion = "v1.0";

        // 执行测试
        eventDto.setStrategyVersion(strategyVersion);

        // 验证结果
        assertEquals(strategyVersion, eventDto.getStrategyVersion());
    }

    @Test
    void testGetAndSetMetricDto() {
        // 准备测试数据
        EventDto eventDto = new EventDto();
        MetricDto metricDto = new MetricDto();

        // 执行测试
        eventDto.setMetricDto(metricDto);

        // 验证结果
        assertEquals(metricDto, eventDto.getMetricDto());
    }

    @Test
    void testToString() {
        // 准备测试数据
        EventDto eventDto = new EventDto();
        eventDto.setEventId(12345L);
        eventDto.setStrategyId("strategy_001");
        eventDto.setStrategyVersion("v1.0");

        // 执行测试
        String result = eventDto.toString();

        // 验证结果
        assertNotNull(result);
        assertTrue(result.contains("12345"));
        assertTrue(result.contains("strategy_001"));
        assertTrue(result.contains("v1.0"));
    }
}