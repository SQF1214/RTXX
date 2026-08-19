package com.goodyear.xiot.base.message;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetricDtoTest {

    @Test
    void testMetricDtoInheritance() {
        // 执行测试
        MetricDto metricDto = new MetricDto();
        
        // 验证结果 - 检查是否继承了ProdPropertyDto的属性
        assertNotNull(metricDto);
        
        // 测试继承的setter和getter方法
        metricDto.setMetric("temperature");
        metricDto.setValue("25.6");
        metricDto.setTimestamp(1234567890L);
        metricDto.setProdNo("prod_001");
        metricDto.setDevNo("dev_001");
        
        assertEquals("temperature", metricDto.getMetric());
        assertEquals("25.6", metricDto.getValue());
        assertEquals(1234567890L, metricDto.getTimestamp().longValue());
        assertEquals("prod_001", metricDto.getProdNo());
        assertEquals("dev_001", metricDto.getDevNo());
    }
}