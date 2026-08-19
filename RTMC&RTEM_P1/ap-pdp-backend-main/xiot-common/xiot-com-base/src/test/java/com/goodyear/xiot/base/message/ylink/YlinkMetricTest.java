package com.goodyear.xiot.base.message.ylink;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class YlinkMetricTest {

    @Test
    void testGetAndSetMetric() {
        // 准备测试数据
        YlinkMetric ylinkMetric = new YlinkMetric();
        String metric = "temperature";

        // 执行测试
        ylinkMetric.setMetric(metric);

        // 验证结果
        assertEquals(metric, ylinkMetric.getMetric());
    }

    @Test
    void testGetAndSetValue() {
        // 准备测试数据
        YlinkMetric ylinkMetric = new YlinkMetric();
        String value = "25.6";

        // 执行测试
        ylinkMetric.setValue(value);

        // 验证结果
        assertEquals(value, ylinkMetric.getValue());
    }

    @Test
    void testGetAndSetTimestamp() {
        // 准备测试数据
        YlinkMetric ylinkMetric = new YlinkMetric();
        Long timestamp = 1234567890L;

        // 执行测试
        ylinkMetric.setTimestamp(timestamp);

        // 验证结果
        assertEquals(timestamp, ylinkMetric.getTimestamp());
    }

    @Test
    void testGetAndSetProdNo() {
        // 准备测试数据
        YlinkMetric ylinkMetric = new YlinkMetric();
        String prodNo = "prod_001";

        // 执行测试
        ylinkMetric.setProdNo(prodNo);

        // 验证结果
        assertEquals(prodNo, ylinkMetric.getProdNo());
    }

    @Test
    void testGetAndSetDevNo() {
        // 准备测试数据
        YlinkMetric ylinkMetric = new YlinkMetric();
        String devNo = "dev_001";

        // 执行测试
        ylinkMetric.setDevNo(devNo);

        // 验证结果
        assertEquals(devNo, ylinkMetric.getDevNo());
    }

    @Test
    void testToString() {
        // 准备测试数据
        YlinkMetric ylinkMetric = new YlinkMetric();
        ylinkMetric.setMetric("temperature");
        ylinkMetric.setValue("25.6");
        ylinkMetric.setTimestamp(1234567890L);
        ylinkMetric.setProdNo("prod_001");
        ylinkMetric.setDevNo("dev_001");

        // 执行测试
        String result = ylinkMetric.toString();

        // 验证结果
        assertNotNull(result);
        assertTrue(result.contains("temperature"));
        assertTrue(result.contains("25.6"));
        assertTrue(result.contains("1234567890"));
        assertTrue(result.contains("prod_001"));
        assertTrue(result.contains("dev_001"));
    }
}