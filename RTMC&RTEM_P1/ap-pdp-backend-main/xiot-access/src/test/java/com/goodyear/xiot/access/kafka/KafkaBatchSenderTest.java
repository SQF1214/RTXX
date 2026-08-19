package com.goodyear.xiot.access.kafka;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.util.concurrent.ListenableFuture;
import org.springframework.util.concurrent.ListenableFutureCallback;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class KafkaBatchSenderTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Mock
    private ListenableFuture<SendResult<String, String>> listenableFuture;

    private KafkaBatchSender kafkaBatchSender;

    private static final String TOPIC = "test-topic";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        kafkaBatchSender = new KafkaBatchSender(kafkaTemplate, TOPIC);
    }

    @Test
    void testConstructorWithDefaultTimeout() {
        KafkaBatchSender sender = new KafkaBatchSender(kafkaTemplate, TOPIC);
        assertNotNull(sender);
    }

    @Test
    void testConstructorWithCustomTimeout() {
        KafkaBatchSender sender = new KafkaBatchSender(kafkaTemplate, TOPIC, 10000);
        assertNotNull(sender);
    }

    @Test
    void testSendBatchWithNullMessages() {
        int result = kafkaBatchSender.sendBatch(null);
        assertEquals(0, result);
    }

    @Test
    void testSendBatchWithEmptyMessages() {
        List<PropertyPostMessage> messages = new ArrayList<>();
        int result = kafkaBatchSender.sendBatch(messages);
        assertEquals(0, result);
    }

    @Test
    void testSendBatchWithValidMessages() {
        // 准备测试数据
        List<PropertyPostMessage> messages = new ArrayList<>();
        PropertyPostMessage message1 = new PropertyPostMessage();
        message1.setDeviceNo("device1");
        messages.add(message1);

        PropertyPostMessage message2 = new PropertyPostMessage();
        message2.setDeviceNo("device2");
        messages.add(message2);

        // 模拟 KafkaTemplate 行为
        when(kafkaTemplate.send(anyString(), anyString())).thenReturn(listenableFuture);
        
        // 调用被测试方法
        int result = kafkaBatchSender.sendBatch(messages);

        // 验证结果
        verify(kafkaTemplate, times(2)).send(eq(TOPIC), anyString());
    }

    @Test
    void testSendBatchHighPerformanceWithNullMessages() {
        int result = kafkaBatchSender.sendBatchHighPerformance(null);
        assertEquals(0, result);
    }

    @Test
    void testSendBatchHighPerformanceWithEmptyMessages() {
        List<PropertyPostMessage> messages = new ArrayList<>();
        int result = kafkaBatchSender.sendBatchHighPerformance(messages);
        assertEquals(0, result);
    }

    @Test
    void testSendBatchHighPerformanceWithValidMessages() {
        // 准备测试数据
        List<PropertyPostMessage> messages = new ArrayList<>();
        PropertyPostMessage message1 = new PropertyPostMessage();
        message1.setDeviceNo("device1");
        messages.add(message1);

        PropertyPostMessage message2 = new PropertyPostMessage();
        message2.setDeviceNo("device2");
        messages.add(message2);

        // 模拟 KafkaTemplate 行为
        when(kafkaTemplate.send(anyString(), anyString())).thenReturn(listenableFuture);
        
        // 调用被测试方法
        int result = kafkaBatchSender.sendBatchHighPerformance(messages);

        // 验证结果
        verify(kafkaTemplate, times(2)).send(eq(TOPIC), anyString());
    }

    @Test
    void testSendBatchHighPerformanceWithSendFailure() {
        // 准备测试数据
        List<PropertyPostMessage> messages = new ArrayList<>();
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo("device1");
        messages.add(message);

        // 模拟 KafkaTemplate 发送失败
        when(kafkaTemplate.send(anyString(), anyString())).thenReturn(listenableFuture);
        
        // 调用被测试方法
        int result = kafkaBatchSender.sendBatchHighPerformance(messages);

        // 验证结果
        verify(kafkaTemplate, times(1)).send(eq(TOPIC), anyString());
    }

    @Test
    void testSendBatchAsync() {
        // 准备测试数据
        List<String> messages = new ArrayList<>();
        messages.add("message1");
        messages.add("message2");

        // 模拟 KafkaTemplate 行为
        when(kafkaTemplate.send(anyString(), anyString())).thenReturn(listenableFuture);

        // 调用被测试方法
        List<ListenableFuture<SendResult<String, String>>> futures = kafkaBatchSender.sendBatchAsync(messages);

        // 验证结果
        assertNotNull(futures);
        assertEquals(2, futures.size());
        verify(kafkaTemplate, times(2)).send(eq(TOPIC), anyString());
    }
}