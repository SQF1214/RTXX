package com.goodyear.xiot.access;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PHDataUpdaterTest {

    @InjectMocks
    private PHDataUpdater phDataUpdater;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testGetLatestTimestamp() {
        // 准备测试数据
        String dataType = "EXT3";
        String timestamp = "20230101120000";
        String key = "latest_processed_timestamp:" + dataType;

        // Mock Redis操作
        when(valueOperations.get(key)).thenReturn(timestamp);

        // 调用被测试方法
        String result = phDataUpdater.getLatestTimestamp(dataType);

        // 验证结果
        assertEquals(timestamp, result);
        verify(valueOperations).get(key);
    }

    @Test
    void testGetLatestTimestampWithException() {
        // 准备测试数据
        String dataType = "EXT3";
        String key = "latest_processed_timestamp:" + dataType;

        // Mock Redis操作抛出异常
        when(valueOperations.get(key)).thenThrow(new RuntimeException("Redis error"));

        // 调用被测试方法
        String result = phDataUpdater.getLatestTimestamp(dataType);

        // 验证结果
        assertNull(result);
        verify(valueOperations).get(key);
    }

    @Test
    void testUpdateLatestTimestamp() {
        // 准备测试数据
        String dataType = "EXT3";
        String timestamp = "20230101120000";
        String key = "latest_processed_timestamp:" + dataType;

        // 调用被测试方法
        phDataUpdater.updateLatestTimestamp(dataType, timestamp);

        // 验证结果
        verify(valueOperations).set(key, timestamp);
    }

    @Test
    void testUpdateLatestTimestampWithException() {
        // 准备测试数据
        String dataType = "EXT3";
        String timestamp = "20230101120000";
        String key = "latest_processed_timestamp:" + dataType;

        // Mock Redis操作抛出异常
        doThrow(new RuntimeException("Redis error")).when(valueOperations).set(key, timestamp);

        // 调用被测试方法（不应抛出异常）
        assertDoesNotThrow(() -> phDataUpdater.updateLatestTimestamp(dataType, timestamp));

        // 验证结果
        verify(valueOperations).set(key, timestamp);
    }

    @Test
    void testShouldProcessFilesBatchWithEmptyList() {
        // 准备测试数据
        List<String> filePaths = new ArrayList<>();

        // 调用被测试方法
        Map<String, Boolean> result = phDataUpdater.shouldProcessFilesBatch(filePaths);

        // 验证结果
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testShouldProcessFilesBatchWithNullList() {
        // 调用被测试方法
        Map<String, Boolean> result = phDataUpdater.shouldProcessFilesBatch(null);

        // 验证结果
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testShouldProcessFilesBatch() {
        // 准备测试数据
        List<String> filePaths = Arrays.asList("file1.csv", "file2.csv");
        List<String> redisKeys = Arrays.asList("file_processed:file1.csv", "file_processed:file2.csv");
        List<String> statuses = Arrays.asList("processed", null);

        // Mock Redis操作
        when(redisTemplate.opsForValue().multiGet(redisKeys)).thenReturn(statuses);

        // 调用被测试方法
        Map<String, Boolean> result = phDataUpdater.shouldProcessFilesBatch(filePaths);

        // 验证结果
        assertNotNull(result);
        assertEquals(2, result.size());
        assertFalse(result.get("file1.csv"));
        assertTrue(result.get("file2.csv"));
    }

    @Test
    void testShouldProcessFilesBatchWithException() {
        // 准备测试数据
        List<String> filePaths = Arrays.asList("file1.csv", "file2.csv");
        List<String> redisKeys = Arrays.asList("file_processed:file1.csv", "file_processed:file2.csv");

        // Mock Redis操作抛出异常
        when(redisTemplate.opsForValue().multiGet(redisKeys)).thenThrow(new RuntimeException("Redis error"));

        // 调用被测试方法
        Map<String, Boolean> result = phDataUpdater.shouldProcessFilesBatch(filePaths);

        // 验证结果
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.get("file1.csv"));
        assertTrue(result.get("file2.csv"));
    }

    @Test
    void testMarkFilesAsProcessedBatchWithEmptyList() {
        // 调用被测试方法
        assertDoesNotThrow(() -> phDataUpdater.markFilesAsProcessedBatch(new ArrayList<>()));

        // 验证没有调用Redis操作
        verify(valueOperations, never()).multiSet(anyMap());
    }

    @Test
    void testMarkFilesAsProcessedBatchWithNullList() {
        // 调用被测试方法
        assertDoesNotThrow(() -> phDataUpdater.markFilesAsProcessedBatch(null));

        // 验证没有调用Redis操作
        verify(valueOperations, never()).multiSet(anyMap());
    }

    @Test
    void testMarkFilesAsProcessedBatch() {
        // 准备测试数据
        List<String> filePaths = Arrays.asList("file1.csv", "file2.csv");
        Map<String, String> expectedData = new HashMap<>();
        expectedData.put("file_processed:file1.csv", "processed");
        expectedData.put("file_processed:file2.csv", "processed");

        // 调用被测试方法
        phDataUpdater.markFilesAsProcessedBatch(filePaths);

        // 验证结果
        verify(valueOperations).multiSet(expectedData);
    }

    @Test
    void testMarkFilesAsProcessedBatchWithException() {
        // 准备测试数据
        List<String> filePaths = Arrays.asList("file1.csv", "file2.csv");
        Map<String, String> expectedData = new HashMap<>();
        expectedData.put("file_processed:file1.csv", "processed");
        expectedData.put("file_processed:file2.csv", "processed");

        // Mock Redis操作抛出异常
        doThrow(new RuntimeException("Redis error")).when(valueOperations).multiSet(expectedData);

        // 调用被测试方法（不应抛出异常）
        assertDoesNotThrow(() -> phDataUpdater.markFilesAsProcessedBatch(filePaths));

        // 验证结果
        verify(valueOperations).multiSet(expectedData);
    }
}