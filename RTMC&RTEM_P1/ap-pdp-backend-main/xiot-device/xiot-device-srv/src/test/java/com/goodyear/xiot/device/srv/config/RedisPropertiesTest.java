package com.goodyear.xiot.device.srv.config;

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
        
        assertEquals(6379, redisProperties.getPortOrDefault());
        assertFalse(redisProperties.isSslEnabled());
    }
    
    @Test
    void testSetAndGetValues() {
        RedisProperties redisProperties = new RedisProperties();
        
        redisProperties.setHost("localhost");
        redisProperties.setPort(6380);
        redisProperties.setPassword("password");
        redisProperties.setDatabase(1);
        redisProperties.setTimeout(Duration.ofSeconds(10));
        redisProperties.setSsl(true);
        
        assertEquals("localhost", redisProperties.getHost());
        assertEquals(Integer.valueOf(6380), redisProperties.getPort());
        assertEquals("password", redisProperties.getPassword());
        assertEquals(Integer.valueOf(1), redisProperties.getDatabase());
        assertEquals(Duration.ofSeconds(10), redisProperties.getTimeout());
        assertTrue(redisProperties.getSsl());
        
        assertEquals(6380, redisProperties.getPortOrDefault());
        assertTrue(redisProperties.isSslEnabled());
    }
    
    @Test
    void testSslWithFalseValue() {
        RedisProperties redisProperties = new RedisProperties();
        redisProperties.setSsl(false);
        
        assertFalse(redisProperties.isSslEnabled());
    }
    
    @Test
    void testPortOrDefaultWithNull() {
        RedisProperties redisProperties = new RedisProperties();
        assertEquals(6379, redisProperties.getPortOrDefault());
    }
}