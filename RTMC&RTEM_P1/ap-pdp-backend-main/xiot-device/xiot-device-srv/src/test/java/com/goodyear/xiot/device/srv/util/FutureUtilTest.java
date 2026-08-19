package com.goodyear.xiot.device.srv.util;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;

class FutureUtilTest {

    @Test
    void testWithinWithCompletedFuture() {
        // 创建一个已经完成的CompletableFuture
        CompletableFuture<String> completedFuture = CompletableFuture.completedFuture("test");
        
        // 在1秒内完成应该成功
        CompletableFuture<String> result = FutureUtil.within(completedFuture, 1, TimeUnit.SECONDS);
        
        assertNotNull(result);
        assertTrue(result.isDone());
        assertFalse(result.isCompletedExceptionally());
        
        try {
            assertEquals("test", result.get()); //NOSONAR
        } catch (Exception e) {
            fail("Should not throw exception"); //NOSONAR
        }
    }

    @Test
    void testWithinWithTimeout() {
        // 创建一个永远不会完成的CompletableFuture
        CompletableFuture<String> neverCompleteFuture = new CompletableFuture<>();
        
        // 设置在100毫秒后超时
        CompletableFuture<String> result = FutureUtil.within(neverCompleteFuture, 100, TimeUnit.MILLISECONDS);
        
        // 等待结果，应该抛出ExecutionException，其中包含TimeoutException
        ExecutionException exception = assertThrows(ExecutionException.class, result::get);
        assertTrue(exception.getCause() instanceof TimeoutException);
    }

    @Test
    void testTimeoutAfter() {
        // 测试timeoutAfter方法
        CompletableFuture<String> timeoutFuture = FutureUtil.timeoutAfter(100, TimeUnit.MILLISECONDS);
        
        assertNotNull(timeoutFuture);
        assertFalse(timeoutFuture.isDone());
        
        // 等待结果，应该抛出ExecutionException，其中包含TimeoutException
        ExecutionException exception = assertThrows(ExecutionException.class, timeoutFuture::get);
        assertTrue(exception.getCause() instanceof TimeoutException);
    }
}