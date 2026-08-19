package com.goodyear.xiot.alarm.srv.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RedisRepositoryConfigTest {

    @InjectMocks
    private RedisRepositoryConfig redisRepositoryConfig;

    @Mock
    private RedisProperties redisProperties;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        
        // 使用反射设置私有字段
        Field field = RedisRepositoryConfig.class.getDeclaredField("redisProperties");
        field.setAccessible(true);
        field.set(redisRepositoryConfig, redisProperties);
    }

    @Test
    void testRedisConnectionFactory() {
        // 准备测试数据
        when(redisProperties.getHost()).thenReturn("localhost");
        when(redisProperties.getPortOrDefault()).thenReturn(6379);
        when(redisProperties.getPassword()).thenReturn("password");
        when(redisProperties.getDatabase()).thenReturn(0);
        when(redisProperties.getTimeout()).thenReturn(null);
        when(redisProperties.isSslEnabled()).thenReturn(false);

        // 执行测试
        RedisConnectionFactory result = redisRepositoryConfig.redisConnectionFactory();

        // 验证结果
        assertNotNull(result);
        assertTrue(result instanceof LettuceConnectionFactory);
    }

    @Test
    void testRedisConnectionFactoryWithoutPasswordAndDatabase() {
        // 准备测试数据
        when(redisProperties.getHost()).thenReturn("localhost");
        when(redisProperties.getPortOrDefault()).thenReturn(6379);
        when(redisProperties.getPassword()).thenReturn(null);
        when(redisProperties.getDatabase()).thenReturn(null);
        when(redisProperties.getTimeout()).thenReturn(null);
        when(redisProperties.isSslEnabled()).thenReturn(false);

        // 执行测试
        RedisConnectionFactory result = redisRepositoryConfig.redisConnectionFactory();

        // 验证结果
        assertNotNull(result);
        assertTrue(result instanceof LettuceConnectionFactory);
    }

    @Test
    void testRedisConnectionFactoryWithSsl() {
        // 准备测试数据
        when(redisProperties.getHost()).thenReturn("localhost");
        when(redisProperties.getPortOrDefault()).thenReturn(6379);
        when(redisProperties.getPassword()).thenReturn(null);
        when(redisProperties.getDatabase()).thenReturn(null);
        when(redisProperties.getTimeout()).thenReturn(null);
        when(redisProperties.isSslEnabled()).thenReturn(true);

        // 执行测试
        RedisConnectionFactory result = redisRepositoryConfig.redisConnectionFactory();

        // 验证结果
        assertNotNull(result);
        assertTrue(result instanceof LettuceConnectionFactory);
    }

    @Test
    void testRedisConnectionFactoryWithCustomTimeout() {
        // 准备测试数据
        when(redisProperties.getHost()).thenReturn("localhost");
        when(redisProperties.getPortOrDefault()).thenReturn(6379);
        when(redisProperties.getPassword()).thenReturn(null);
        when(redisProperties.getDatabase()).thenReturn(null);
        when(redisProperties.getTimeout()).thenReturn(java.time.Duration.ofMillis(5000));
        when(redisProperties.isSslEnabled()).thenReturn(false);

        // 执行测试
        RedisConnectionFactory result = redisRepositoryConfig.redisConnectionFactory();

        // 验证结果
        assertNotNull(result);
        assertTrue(result instanceof LettuceConnectionFactory);
    }

    @Test
    void testRedisConnectionFactoryWithoutHost() {
        // 准备测试数据
        when(redisProperties.getHost()).thenReturn(null);

        // 执行测试并验证异常
        assertThrows(IllegalStateException.class, () -> redisRepositoryConfig.redisConnectionFactory());
    }

    @Test
    void testRedisTemplate() {
        // 准备测试数据
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        // 执行测试
        RedisTemplate<String, Object> result = redisRepositoryConfig.redisTemplate(connectionFactory);

        // 验证结果
        assertNotNull(result);
        assertEquals(connectionFactory, result.getConnectionFactory());
        assertTrue(result.getKeySerializer() instanceof StringRedisSerializer);
        assertTrue(result.getHashKeySerializer() instanceof StringRedisSerializer);
        assertTrue(result.getValueSerializer() instanceof Jackson2JsonRedisSerializer);
        assertTrue(result.getHashValueSerializer() instanceof Jackson2JsonRedisSerializer);
    }
}