package com.goodyear.xiot.gateway.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RedisRepositoryConfigTest {

    private RedisRepositoryConfig redisRepositoryConfig;

    @Mock
    private RedisProperties redisProperties;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        redisRepositoryConfig = new RedisRepositoryConfig();
        
        // 使用反射设置私有字段
        try {
            java.lang.reflect.Field field = RedisRepositoryConfig.class.getDeclaredField("redisProperties");
            field.setAccessible(true);
            field.set(redisRepositoryConfig, redisProperties);
        } catch (Exception e) {
            fail("Failed to set redisProperties field: " + e.getMessage());
        }
    }

    @Test
    void testConstructor() {
        assertNotNull(redisRepositoryConfig);
    }

    @Test
    void testRedisConnectionFactoryWithNullHost() {
        // Setup
        when(redisProperties.getHost()).thenReturn(null);

        // Execute & Verify
        assertThrows(IllegalStateException.class, () -> {
            redisRepositoryConfig.redisConnectionFactory();
        });
    }

    @Test
    void testRedisConnectionFactoryWithValidHost() {
        // Setup
        when(redisProperties.getHost()).thenReturn("localhost");
        when(redisProperties.getPortOrDefault()).thenReturn(6379);

        // Execute
        RedisConnectionFactory factory = redisRepositoryConfig.redisConnectionFactory();

        // Verify
        assertNotNull(factory);
    }

    @Test
    void testRedisTemplate() {
        // Setup
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        // Execute
        RedisTemplate<String, Object> redisTemplate = redisRepositoryConfig.redisTemplate(connectionFactory);

        // Verify
        assertNotNull(redisTemplate);
        assertEquals(connectionFactory, redisTemplate.getConnectionFactory());
    }
}