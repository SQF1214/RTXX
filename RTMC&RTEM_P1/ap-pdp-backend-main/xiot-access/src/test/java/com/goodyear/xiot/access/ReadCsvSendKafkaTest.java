package com.goodyear.xiot.access;

import com.goodyear.xiot.access.csv.S3Service;
import com.goodyear.xiot.access.csv.UnifiedCsvParser;
import com.goodyear.xiot.access.dto.*;
import com.goodyear.xiot.access.kafka.KafkaBatchSender;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.kafka.core.KafkaTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ReadCsvSendKafkaTest {

    private ReadCsvSendKafka readCsvSendKafka;

    @Mock
    private S3Service s3Service;

    @Mock
    private PHDataUpdater phDataUpdater;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        // 创建 ReadCsvSendKafka 实例
        readCsvSendKafka = new ReadCsvSendKafka(kafkaTemplate);
        
        // 设置 RedisTemplate mock
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        
        // 使用反射设置私有字段
        try {
            java.lang.reflect.Field s3ServiceField = ReadCsvSendKafka.class.getDeclaredField("s3Service");
            s3ServiceField.setAccessible(true);
            s3ServiceField.set(readCsvSendKafka, s3Service);
            
            java.lang.reflect.Field phDataUpdaterField = ReadCsvSendKafka.class.getDeclaredField("phDataUpdater");
            phDataUpdaterField.setAccessible(true);
            phDataUpdaterField.set(readCsvSendKafka, phDataUpdater);
            
            // 设置一些测试用的路径值
            java.lang.reflect.Field s3PressurePhPrefixField = ReadCsvSendKafka.class.getDeclaredField("S3_PRESSURE_PH_PREFIX");
            s3PressurePhPrefixField.setAccessible(true);
            s3PressurePhPrefixField.set(readCsvSendKafka, "test/ext/");
            
            java.lang.reflect.Field s3ElectricityPrefixField = ReadCsvSendKafka.class.getDeclaredField("S3_ELECTRICITY_PREFIX");
            s3ElectricityPrefixField.setAccessible(true);
            s3ElectricityPrefixField.set(readCsvSendKafka, "test/rtem/");
            
            java.lang.reflect.Field s3ElectricityMsPrefixField = ReadCsvSendKafka.class.getDeclaredField("S3_ELECTRICITY_MS_PREFIX");
            s3ElectricityMsPrefixField.setAccessible(true);
            s3ElectricityMsPrefixField.set(readCsvSendKafka, "test/elc/");
            
            java.lang.reflect.Field localPressurePhDirField = ReadCsvSendKafka.class.getDeclaredField("LOCAL_PRESSURE_PH_DIR");
            localPressurePhDirField.setAccessible(true);
            localPressurePhDirField.set(readCsvSendKafka, "./test/data/ext/");
            
            java.lang.reflect.Field localElectricityDirField = ReadCsvSendKafka.class.getDeclaredField("LOCAL_ELECTRICITY_DIR");
            localElectricityDirField.setAccessible(true);
            localElectricityDirField.set(readCsvSendKafka, "./test/data/rtem/");
            
            java.lang.reflect.Field localElectricityMsDirField = ReadCsvSendKafka.class.getDeclaredField("LOCAL_ELECTRICITY_MS_DIR");
            localElectricityMsDirField.setAccessible(true);
            localElectricityMsDirField.set(readCsvSendKafka, "./test/data/elc/");
            
            java.lang.reflect.Field readFromS3Field = ReadCsvSendKafka.class.getDeclaredField("readFromS3");
            readFromS3Field.setAccessible(true);
            readFromS3Field.set(readCsvSendKafka, true);
            
        } catch (Exception e) {
            fail("Failed to set up test: " + e.getMessage());
        }
    }

    @Test
    void testParseTimestampFromString() {
        // 测试正常情况 - 匹配 YYYYMMDD_HHMMSS 格式
        String fileName1 = "device_20230515_103000.csv";
        String result1 = readCsvSendKafka.parseTimestampFromString(fileName1);
        assertEquals("20230515103000", result1);

        // 测试正常情况 - 匹配 YYYY-MM-DD-HH-MM-SS 格式 (generic)
        String fileName2 = "device_2023-05-15-10-30-00.csv";
        String result2 = readCsvSendKafka.parseTimestampFromString(fileName2);
        assertEquals("20230515103000", result2);

        // 测试正常情况 - 匹配 pul_mixer-plc-1000ms-CNP04_YYYY-MM-DD-HH-MM-SS 格式
        String fileName3 = "pul_mixer-plc-1000ms-CNP04_2023-05-15-10-30-00.csv";
        String result3 = readCsvSendKafka.parseTimestampFromString(fileName3);
        assertEquals("20230515103000", result3);

        // 测试不匹配的情况
        String fileName4 = "invalid_file.csv";
        String result4 = readCsvSendKafka.parseTimestampFromString(fileName4);
        assertNull(result4);
    }

    @Test
    void testParseTimestampFromS3Key() {
        // 测试正常情况 - 匹配 YYYYMMDD_HHMMSS 格式
        String s3Key1 = "folder/device_20230515_103000.csv";
        String result1 = readCsvSendKafka.parseTimestampFromS3Key(s3Key1);
        assertEquals("20230515103000", result1);

        // 测试不匹配的情况
        String s3Key2 = "folder/invalid_file.csv";
        String result2 = readCsvSendKafka.parseTimestampFromS3Key(s3Key2);
        assertNull(result2);
    }

    @Test
    void testSendToKafkaWithMessages() {
        // 准备测试数据
        List<PropertyPostMessage> messages = new ArrayList<>();
        messages.add(new PropertyPostMessage());
        messages.add(new PropertyPostMessage());

        // Mock KafkaBatchSender 的构造函数行为
        try (MockedConstruction<KafkaBatchSender> mocked = mockConstruction(KafkaBatchSender.class, (mock, context) -> {
            when(mock.sendBatchHighPerformance(anyList())).thenReturn(2);
        })) {
            // 执行测试
            assertDoesNotThrow(() -> {
                java.lang.reflect.Method method = ReadCsvSendKafka.class.getDeclaredMethod("sendToKafka", List.class, String.class);
                method.setAccessible(true);
                method.invoke(readCsvSendKafka, messages, "TEST");
            });
            
            // 验证 KafkaBatchSender 被正确创建并调用了 sendBatchHighPerformance 方法
            assertEquals(1, mocked.constructed().size());
            verify(mocked.constructed().get(0), times(1)).sendBatchHighPerformance(messages);
        }
    }

    @Test
    void testSendToKafkaWithoutMessages() {
        // 准备空的测试数据
        List<PropertyPostMessage> messages = new ArrayList<>();

        // Mock KafkaBatchSender 的构造函数行为
        try (MockedConstruction<KafkaBatchSender> mocked = mockConstruction(KafkaBatchSender.class, (mock, context) -> {
            // 不需要设置任何行为，因为方法不会被调用
        })) {
            // 执行测试
            assertDoesNotThrow(() -> {
                java.lang.reflect.Method method = ReadCsvSendKafka.class.getDeclaredMethod("sendToKafka", List.class, String.class);
                method.setAccessible(true);
                method.invoke(readCsvSendKafka, messages, "TEST");
            });
            
            // 验证 KafkaBatchSender 没有被创建
            assertEquals(0, mocked.constructed().size());
        }
    }

    @Test
    void testWithRedisRetrySuccess() throws Exception {
        // 创建一个简单的 Callable 操作
        Callable<String> operation = () -> "success";

        // 执行测试
        java.lang.reflect.Method method = ReadCsvSendKafka.class.getDeclaredMethod("withRedisRetry", Callable.class);
        method.setAccessible(true);
        String result = (String) method.invoke(readCsvSendKafka, operation);

        // 验证结果
        assertEquals("success", result);
    }

    @Test
    void testWithRedisRetryOnException() throws Exception {
        // 创建一个抛出异常的 Callable 操作
        Callable<String> operation = () -> {
            throw new io.lettuce.core.RedisCommandTimeoutException("Redis timeout");
        };

        // 执行测试
        java.lang.reflect.Method method = ReadCsvSendKafka.class.getDeclaredMethod("withRedisRetry", Callable.class);
        method.setAccessible(true);
        
        // 验证最终会抛出异常
        assertThrows(java.lang.reflect.InvocationTargetException.class, () -> {
            method.invoke(readCsvSendKafka, operation);
        });
    }
}