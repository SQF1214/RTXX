package com.goodyear.xiot.alarm.srv.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class KafkaPropertiesConfigTest {

    private KafkaPropertiesConfig kafkaPropertiesConfig;

    @BeforeEach
    void setUp() {
        kafkaPropertiesConfig = new KafkaPropertiesConfig();
    }

    @Test
    void testBasicGettersAndSetters() {
        // 准备测试数据
        String bootstrapServers = "localhost:9092";
        Map<String, String> properties = new HashMap<>();
        properties.put("security.protocol", "SSL");

        // 执行测试
        kafkaPropertiesConfig.setBootstrapServers(bootstrapServers);
        kafkaPropertiesConfig.setProperties(properties);

        // 验证结果
        assertEquals(bootstrapServers, kafkaPropertiesConfig.getBootstrapServers());
        assertEquals(properties, kafkaPropertiesConfig.getProperties());
    }

    @Test
    void testProducerGettersAndSetters() {
        // 准备测试数据
        KafkaPropertiesConfig.Producer producer = new KafkaPropertiesConfig.Producer();
        producer.setRetries(3);
        producer.setBatchSize(16384);
        producer.setBufferMemory(33554432L);
        producer.setKeySerializer("org.apache.kafka.common.serialization.StringSerializer");
        producer.setValueSerializer("org.apache.kafka.common.serialization.StringSerializer");
        
        Map<String, String> properties = new HashMap<>();
        properties.put("enable.idempotence", "true");
        producer.setProperties(properties);

        // 执行测试
        kafkaPropertiesConfig.setProducer(producer);

        // 验证结果
        assertEquals(producer, kafkaPropertiesConfig.getProducer());
        assertEquals(3, producer.getRetries().intValue());
        assertEquals(16384, producer.getBatchSize().intValue());
        assertEquals(33554432L, producer.getBufferMemory().longValue());
        assertEquals("org.apache.kafka.common.serialization.StringSerializer", producer.getKeySerializer());
        assertEquals("org.apache.kafka.common.serialization.StringSerializer", producer.getValueSerializer());
        assertEquals(properties, producer.getProperties());
    }

    @Test
    void testConsumerGettersAndSetters() {
        // 准备测试数据
        KafkaPropertiesConfig.Consumer consumer = new KafkaPropertiesConfig.Consumer();
        consumer.setGroupId("test-group");
        consumer.setEnableAutoCommit(true);
        consumer.setAutoCommitInterval("1000");
        consumer.setAutoOffsetReset("earliest");
        consumer.setKeyDeserializer("org.apache.kafka.common.serialization.StringDeserializer");
        consumer.setValueDeserializer("org.apache.kafka.common.serialization.StringDeserializer");
        
        Map<String, String> properties = new HashMap<>();
        properties.put("isolation.level", "read_committed");
        consumer.setProperties(properties);

        // 执行测试
        kafkaPropertiesConfig.setConsumer(consumer);

        // 验证结果
        assertEquals(consumer, kafkaPropertiesConfig.getConsumer());
        assertEquals("test-group", consumer.getGroupId());
        assertTrue(consumer.getEnableAutoCommit());
        assertEquals("1000", consumer.getAutoCommitInterval());
        assertEquals("earliest", consumer.getAutoOffsetReset());
        assertEquals("org.apache.kafka.common.serialization.StringDeserializer", consumer.getKeyDeserializer());
        assertEquals("org.apache.kafka.common.serialization.StringDeserializer", consumer.getValueDeserializer());
        assertEquals(properties, consumer.getProperties());
    }
}