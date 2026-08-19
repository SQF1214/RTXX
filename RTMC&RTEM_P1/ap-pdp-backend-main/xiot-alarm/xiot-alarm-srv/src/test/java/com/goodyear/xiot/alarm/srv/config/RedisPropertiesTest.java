package com.goodyear.xiot.alarm.srv.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RedisPropertiesTest {

    private RedisProperties redisProperties;

    @BeforeEach
    void setUp() {
        redisProperties = new RedisProperties();
    }

    @Test
    void testGetPortOrDefaultWithPortSet() {
        // 准备测试数据
        redisProperties.setPort(6380);

        // 执行测试
        int result = redisProperties.getPortOrDefault();

        // 验证结果
        assertEquals(6380, result);
    }

    @Test
    void testGetPortOrDefaultWithPortNotSet() {
        // 准备测试数据
        redisProperties.setPort(null);

        // 执行测试
        int result = redisProperties.getPortOrDefault();

        // 验证结果
        assertEquals(6379, result); // 默认端口
    }

    @Test
    void testIsSslEnabledWithTrue() {
        // 准备测试数据
        redisProperties.setSsl(true);

        // 执行测试
        boolean result = redisProperties.isSslEnabled();

        // 验证结果
        assertTrue(result);
    }

    @Test
    void testIsSslEnabledWithFalse() {
        // 准备测试数据
        redisProperties.setSsl(false);

        // 执行测试
        boolean result = redisProperties.isSslEnabled();

        // 验证结果
        assertFalse(result);
    }

    @Test
    void testIsSslEnabledWithNull() {
        // 准备测试数据
        redisProperties.setSsl(null);

        // 执行测试
        boolean result = redisProperties.isSslEnabled();

        // 验证结果
        assertFalse(result);
    }

    @Test
    void testBasicGettersAndSetters() {
        // 准备测试数据
        String host = "localhost";
        Integer port = 6379;
        String password = "password";
        Integer database = 0;
        Duration timeout = Duration.ofSeconds(10);
        Boolean ssl = true;

        // 执行测试
        redisProperties.setHost(host);
        redisProperties.setPort(port);
        redisProperties.setPassword(password);
        redisProperties.setDatabase(database);
        redisProperties.setTimeout(timeout);
        redisProperties.setSsl(ssl);

        // 验证结果
        assertEquals(host, redisProperties.getHost());
        assertEquals(port, redisProperties.getPort());
        assertEquals(password, redisProperties.getPassword());
        assertEquals(database, redisProperties.getDatabase());
        assertEquals(timeout, redisProperties.getTimeout());
        assertEquals(ssl, redisProperties.getSsl());
    }
}