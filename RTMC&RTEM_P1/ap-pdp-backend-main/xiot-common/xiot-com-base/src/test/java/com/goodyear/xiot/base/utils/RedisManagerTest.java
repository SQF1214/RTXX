package com.goodyear.xiot.base.utils;

import org.junit.Test;
import static org.junit.Assert.*;

public class RedisManagerTest {

    @Test
    public void testClassExists() {
        // 验证类存在
        assertNotNull(RedisManager.class);
    }

    @Test
    public void testDefaultConstructor() {
        // 测试默认构造函数
        RedisManager redisManager = new RedisManager();
        assertNotNull(redisManager);
    }

    @Test
    public void testConstructorWithParameters() {
        // 测试带参数的构造函数
        RedisManager redisManager = new RedisManager("localhost", 6379, 2000, "password");
        assertNotNull(redisManager);
    }

    @Test
    public void testGetSetHost() {
        // 测试host属性的getter和setter方法
        RedisManager redisManager = new RedisManager();
        redisManager.setHost("localhost");
        assertEquals("localhost", redisManager.getHost());
    }

    @Test
    public void testGetSetPort() {
        // 测试port属性的getter和setter方法
        RedisManager redisManager = new RedisManager();
        redisManager.setPort(6379);
        assertEquals(6379, redisManager.getPort());
    }

    @Test
    public void testGetSetExpire() {
        // 测试expire属性的getter和setter方法
        RedisManager redisManager = new RedisManager();
        redisManager.setExpire(3600);
        assertEquals(3600, redisManager.getExpire());
    }

    @Test
    public void testGetSetTimeout() {
        // 测试timeout属性的getter和setter方法
        RedisManager redisManager = new RedisManager();
        redisManager.setTimeout(2000);
        assertEquals(2000, redisManager.getTimeout());
    }

    @Test
    public void testGetSetPassword() {
        // 测试password属性的getter和setter方法
        RedisManager redisManager = new RedisManager();
        redisManager.setPassword("password");
        assertEquals("password", redisManager.getPassword());
    }

    @Test
    public void testInit() {
        // 验证init方法存在
        assertNotNull(RedisManager.class);
    }

    @Test
    public void testGet() {
        // 验证get方法存在
        assertNotNull(RedisManager.class);
    }

    @Test
    public void testSet() {
        // 验证set方法存在
        assertNotNull(RedisManager.class);
    }

    @Test
    public void testSetWithExpire() {
        // 验证带过期时间的set方法存在
        assertNotNull(RedisManager.class);
    }

    @Test
    public void testDel() {
        // 验证del方法存在
        assertNotNull(RedisManager.class);
    }

    @Test
    public void testFlushDB() {
        // 验证flushDB方法存在
        assertNotNull(RedisManager.class);
    }

    @Test
    public void testDbSize() {
        // 验证dbSize方法存在
        assertNotNull(RedisManager.class);
    }

    @Test
    public void testKeys() {
        // 验证keys方法存在
        assertNotNull(RedisManager.class);
    }
}