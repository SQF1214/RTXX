package com.goodyear.xiot.alarm.srv.config;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.core.KafkaAdmin;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KafkaConfigTest {

    @InjectMocks
    private KafkaConfig kafkaConfig;

    @Mock
    private KafkaPropertiesConfig kafkaProperties;

    @Mock
    private KafkaAdmin kafkaAdmin;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testKafkaAdmin() {
        // 准备测试数据
        Map<String, String> properties = new HashMap<>();
        properties.put("security.protocol", "SSL");
        
        when(kafkaProperties.getBootstrapServers()).thenReturn("localhost:9092");
        when(kafkaProperties.getProperties()).thenReturn(properties);

        // 执行测试
        KafkaAdmin result = kafkaConfig.kafkaAdmin();

        // 验证结果
        assertNotNull(result);
        Map<String, Object> config = result.getConfigurationProperties();
        assertEquals("localhost:9092", config.get(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG));
        assertEquals("SSL", config.get("security.protocol"));
    }

    @Test
    void testKafkaAdminWithNullProperties() {
        // 准备测试数据
        when(kafkaProperties.getBootstrapServers()).thenReturn("localhost:9092");
        when(kafkaProperties.getProperties()).thenReturn(null);

        // 执行测试
        KafkaAdmin result = kafkaConfig.kafkaAdmin();

        // 验证结果
        assertNotNull(result);
        Map<String, Object> config = result.getConfigurationProperties();
        assertEquals("localhost:9092", config.get(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG));
    }

    @Test
    void testAdminClient() {
        // 准备测试数据
        Map<String, Object> adminConfig = new HashMap<>();
        adminConfig.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        
        when(kafkaAdmin.getConfigurationProperties()).thenReturn(adminConfig);
        when(kafkaProperties.getProperties()).thenReturn(null);

        // 执行测试
        AdminClient result = kafkaConfig.adminClient(kafkaAdmin);

        // 验证结果
        assertNotNull(result);
    }

    @Test
    void testAdminClientWithProperties() {
        // 准备测试数据
        Map<String, Object> adminConfig = new HashMap<>();
        adminConfig.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        
        Map<String, String> properties = new HashMap<>();
        properties.put("security.protocol", "SSL");
        
        when(kafkaAdmin.getConfigurationProperties()).thenReturn(adminConfig);
        when(kafkaProperties.getProperties()).thenReturn(properties);

        // 执行测试
        AdminClient result = kafkaConfig.adminClient(kafkaAdmin);

        // 验证结果
        assertNotNull(result);
    }
}