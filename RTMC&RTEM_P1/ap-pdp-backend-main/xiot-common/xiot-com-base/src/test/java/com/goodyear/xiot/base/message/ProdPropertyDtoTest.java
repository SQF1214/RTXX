package com.goodyear.xiot.base.message;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProdPropertyDtoTest {

    @Test
    void testGetAndSetMetric() {
        // 准备测试数据
        ProdPropertyDto prodPropertyDto = new ProdPropertyDto();
        String metric = "temperature";

        // 执行测试
        prodPropertyDto.setMetric(metric);

        // 验证结果
        assertEquals(metric, prodPropertyDto.getMetric());
    }

    @Test
    void testGetAndSetValue() {
        // 准备测试数据
        ProdPropertyDto prodPropertyDto = new ProdPropertyDto();
        String value = "25.6";

        // 执行测试
        prodPropertyDto.setValue(value);

        // 验证结果
        assertEquals(value, prodPropertyDto.getValue());
    }

    @Test
    void testGetAndSetTimestamp() {
        // 准备测试数据
        ProdPropertyDto prodPropertyDto = new ProdPropertyDto();
        Long timestamp = 1234567890L;

        // 执行测试
        prodPropertyDto.setTimestamp(timestamp);

        // 验证结果
        assertEquals(timestamp, prodPropertyDto.getTimestamp());
    }

    @Test
    void testGetAndSetProdNo() {
        // 准备测试数据
        ProdPropertyDto prodPropertyDto = new ProdPropertyDto();
        String prodNo = "prod_001";

        // 执行测试
        prodPropertyDto.setProdNo(prodNo);

        // 验证结果
        assertEquals(prodNo, prodPropertyDto.getProdNo());
    }

    @Test
    void testGetAndSetDevNo() {
        // 准备测试数据
        ProdPropertyDto prodPropertyDto = new ProdPropertyDto();
        String devNo = "dev_001";

        // 执行测试
        prodPropertyDto.setDevNo(devNo);

        // 验证结果
        assertEquals(devNo, prodPropertyDto.getDevNo());
    }

    @Test
    void testToString() {
        // 准备测试数据
        ProdPropertyDto prodPropertyDto = new ProdPropertyDto();
        prodPropertyDto.setMetric("temperature");
        prodPropertyDto.setValue("25.6");
        prodPropertyDto.setTimestamp(1234567890L);
        prodPropertyDto.setProdNo("prod_001");
        prodPropertyDto.setDevNo("dev_001");

        // 执行测试
        String result = prodPropertyDto.toString();

        // 验证结果
        assertNotNull(result);
        assertTrue(result.contains("temperature"));
        assertTrue(result.contains("25.6"));
        assertTrue(result.contains("1234567890"));
        assertTrue(result.contains("prod_001"));
        assertTrue(result.contains("dev_001"));
    }
}