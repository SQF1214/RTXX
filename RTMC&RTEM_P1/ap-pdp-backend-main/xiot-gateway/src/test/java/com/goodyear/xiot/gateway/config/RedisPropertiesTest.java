package com.goodyear.xiot.gateway.config;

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
    void testDefaultValues() {
        assertNull(redisProperties.getHost());
        assertNull(redisProperties.getPort());
        assertNull(redisProperties.getPassword());
        assertNull(redisProperties.getDatabase());
        assertNull(redisProperties.getTimeout());
        assertNull(redisProperties.getSsl());
    }

    @Test
    void testGettersAndSetters() {
        // Test host
        redisProperties.setHost("localhost");
        assertEquals("localhost", redisProperties.getHost());

        // Test port
        redisProperties.setPort(6379);
        assertEquals(Integer.valueOf(6379), redisProperties.getPort());

        // Test password
        redisProperties.setPassword("password");
        assertEquals("password", redisProperties.getPassword());

        // Test database
        redisProperties.setDatabase(1);
        assertEquals(Integer.valueOf(1), redisProperties.getDatabase());

        // Test timeout
        Duration timeout = Duration.ofSeconds(10);
        redisProperties.setTimeout(timeout);
        assertEquals(timeout, redisProperties.getTimeout());

        // Test ssl
        redisProperties.setSsl(true);
        assertEquals(Boolean.TRUE, redisProperties.getSsl());
    }

    @Test
    void testGetPortOrDefault() {
        // Test when port is null
        assertEquals(6379, redisProperties.getPortOrDefault());

        // Test when port is set
        redisProperties.setPort(1234);
        assertEquals(1234, redisProperties.getPortOrDefault());
    }

    @Test
    void testIsSslEnabled() {
        // Test when ssl is null
        assertFalse(redisProperties.isSslEnabled());

        // Test when ssl is false
        redisProperties.setSsl(false);
        assertFalse(redisProperties.isSslEnabled());

        // Test when ssl is true
        redisProperties.setSsl(true);
        assertTrue(redisProperties.isSslEnabled());
    }

    @Test
    void testComponentAnnotation() {
        assertTrue(RedisProperties.class.isAnnotationPresent(org.springframework.stereotype.Component.class));
    }

    @Test
    void testConfigurationPropertiesAnnotation() {
        assertTrue(RedisProperties.class.isAnnotationPresent(org.springframework.boot.context.properties.ConfigurationProperties.class));
        org.springframework.boot.context.properties.ConfigurationProperties annotation = RedisProperties.class.getAnnotation(org.springframework.boot.context.properties.ConfigurationProperties.class);
        assertEquals("spring.redis", annotation.prefix());
    }
}