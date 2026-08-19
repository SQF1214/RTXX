//package com.goodyear.xiot.oauth.cache;
//
//import com.goodyear.xiot.oauth.cache.CustomizedRedisCacheManager;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.data.redis.cache.RedisCache;
//import org.springframework.data.redis.cache.RedisCacheConfiguration;
//import org.springframework.data.redis.cache.RedisCacheWriter;
//
//import java.time.Duration;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class CustomizedRedisCacheManagerTest {
//
//    @Test
//    public void testCreateRedisCacheWithoutTtl() {
//        RedisCacheWriter cacheWriter = mock(RedisCacheWriter.class);
//        RedisCacheConfiguration defaultCacheConfig = RedisCacheConfiguration.defaultCacheConfig();
//
//        CustomizedRedisCacheManager cacheManager = new CustomizedRedisCacheManager(cacheWriter, defaultCacheConfig);
//
//        RedisCache cache = cacheManager.createRedisCache("testCache", defaultCacheConfig);
//
//        assertNotNull(cache);
//    }
//
//    @Test
//    public void testCreateRedisCacheWithTtl() {
//        RedisCacheWriter cacheWriter = mock(RedisCacheWriter.class);
//        RedisCacheConfiguration defaultCacheConfig = RedisCacheConfiguration.defaultCacheConfig();
//
//        CustomizedRedisCacheManager cacheManager = new CustomizedRedisCacheManager(cacheWriter, defaultCacheConfig);
//
//        // 测试带TTL的缓存名称
//        RedisCache cache = cacheManager.createRedisCache("testCache#3600", defaultCacheConfig);
//
//        assertNotNull(cache);
//    }
//}