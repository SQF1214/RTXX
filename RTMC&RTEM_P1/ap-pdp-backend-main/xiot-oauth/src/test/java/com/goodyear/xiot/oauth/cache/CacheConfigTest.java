//package com.goodyear.xiot.oauth.cache;
//
//import com.goodyear.xiot.oauth.cache.CacheConfig;
//import com.goodyear.xiot.oauth.cache.CustomizedRedisCacheManager;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.data.redis.connection.RedisConnectionFactory;
//import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
//import org.springframework.test.util.ReflectionTestUtils;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class CacheConfigTest {
//
//    @Test
//    public void testCacheManager() {
//        CacheConfig cacheConfig = new CacheConfig();
//
//        // 创建一个模拟的RedisConnectionFactory
//        RedisConnectionFactory connectionFactory = mock(LettuceConnectionFactory.class);
//
//        // 调用方法
//        Object cacheManager = cacheConfig.cacheManager(connectionFactory);
//
//        // 验证返回的是CustomizedRedisCacheManager实例
//        assertNotNull(cacheManager);
//        assertTrue(cacheManager instanceof CustomizedRedisCacheManager);
//    }
//}