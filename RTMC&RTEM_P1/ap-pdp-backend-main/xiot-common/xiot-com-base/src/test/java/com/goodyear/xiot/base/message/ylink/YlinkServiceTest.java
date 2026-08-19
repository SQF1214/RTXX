package com.goodyear.xiot.base.message.ylink;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class YlinkServiceTest {

    @Test
    void testGetAndSetService() {
        // 准备测试数据
        YlinkService ylinkService = new YlinkService();
        String service = "testService";

        // 执行测试
        ylinkService.setService(service);

        // 验证结果
        assertEquals(service, ylinkService.getService());
    }

    @Test
    void testGetAndSetParams() {
        // 准备测试数据
        YlinkService ylinkService = new YlinkService();
        Map<String, String> params = new HashMap<>();
        params.put("param1", "value1");
        params.put("param2", "value2");

        // 执行测试
        ylinkService.setParams(params);

        // 验证结果
        assertEquals(params, ylinkService.getParams());
        assertEquals(2, ylinkService.getParams().size());
        assertEquals("value1", ylinkService.getParams().get("param1"));
        assertEquals("value2", ylinkService.getParams().get("param2"));
    }

    @Test
    void testDefaultParams() {
        // 准备测试数据
        YlinkService ylinkService = new YlinkService();

        // 验证结果
        assertNotNull(ylinkService.getParams());
        assertTrue(ylinkService.getParams().isEmpty());
    }

    @Test
    void testToString() {
        // 准备测试数据
        YlinkService ylinkService = new YlinkService();
        ylinkService.setService("testService");
        
        Map<String, String> params = new HashMap<>();
        params.put("param1", "value1");
        ylinkService.setParams(params);

        // 执行测试
        String result = ylinkService.toString();

        // 验证结果
        assertNotNull(result);
        assertTrue(result.contains("testService"));
        assertTrue(result.contains("param1"));
        assertTrue(result.contains("value1"));
    }
}