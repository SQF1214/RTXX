package com.goodyear.xiot.access.redis;

import org.junit.jupiter.api.Test;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class RedisPropertiesTest {

    @Test
    void testDefaultValues() {
        RedisProperties redisProperties = new RedisProperties();
        
        assertNull(redisProperties.getHost());
        assertNull(redisProperties.getPort());
        assertNull(redisProperties.getPassword());
        assertNull(redisProperties.getDatabase());
        assertNull(redisProperties.getTimeout());
        assertNull(redisProperties.getSsl());
        
        // 测试默认端口方法
        assertEquals(6379, redisProperties.getPortOrDefault());
        
        // 测试SSL启用方法
        assertFalse(redisProperties.isSslEnabled());
    }

    @Test
    void testSetAndGetValues() {
        RedisProperties redisProperties = new RedisProperties();
        
        // 设置值
        redisProperties.setHost("localhost");
        redisProperties.setPort(6380);
        redisProperties.setPassword("password");
        redisProperties.setDatabase(1);
        redisProperties.setTimeout(Duration.ofSeconds(5));
        redisProperties.setSsl(true);
        
        // 验证值
        assertEquals("localhost", redisProperties.getHost());
        assertEquals(Integer.valueOf(6380), redisProperties.getPort());
        assertEquals("password", redisProperties.getPassword());
        assertEquals(Integer.valueOf(1), redisProperties.getDatabase());
        assertEquals(Duration.ofSeconds(5), redisProperties.getTimeout());
        assertTrue(redisProperties.getSsl());
        
        // 测试端口方法
        assertEquals(6380, redisProperties.getPortOrDefault());
        
        // 测试SSL启用方法
        assertTrue(redisProperties.isSslEnabled());
    }

    @Test
    void testSslEnabledWithFalseValue() {
        RedisProperties redisProperties = new RedisProperties();
        redisProperties.setSsl(false);
        
        assertFalse(redisProperties.isSslEnabled());
    }

    @Test
    void testSslEnabledWithNullValue() {
        RedisProperties redisProperties = new RedisProperties();
        // ssl保持为null
        
        assertFalse(redisProperties.isSslEnabled());
    }
}