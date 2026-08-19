//package com.goodyear.xiot.oauth.service.impl;
//
//import com.goodyear.xiot.oauth.service.impl.ResourceServiceImpl;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.data.redis.core.HashOperations;
//
//import java.util.*;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class ResourceServiceImplTest {
//
//    @Test
//    public void testInitData() {
//        // Mock RedisTemplate和HashOperations
//        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
//        HashOperations<String, Object, Object> hashOperations = mock(HashOperations.class);
//
//        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
//
//        ResourceServiceImpl resourceService = new ResourceServiceImpl(redisTemplate);
//
//        // 调用initData方法
//        resourceService.initData();
//
//        // 验证是否调用了redisTemplate.opsForHash().putAll()方法
//        verify(redisTemplate, times(1)).opsForHash();
//        verify(hashOperations, times(1)).putAll(anyString(), anyMap());
//    }
//}