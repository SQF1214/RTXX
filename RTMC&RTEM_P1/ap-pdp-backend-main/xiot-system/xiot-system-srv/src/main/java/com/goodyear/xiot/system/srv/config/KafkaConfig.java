package com.goodyear.xiot.system.srv.config;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin;

import java.util.HashMap;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/6 9:35
 **/
@Configuration
@RequiredArgsConstructor
public class KafkaConfig {

    private final KafkaPropertiesConfig kafkaProperties;

    @Bean
    public KafkaAdmin kafkaAdmin() {
        Map<String, Object> configs = new HashMap<>();
        configs.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafkaProperties.getBootstrapServers());

        // 添加安全配置
        // 修复空指针异常：检查 getProperties() 是否为 null
        if (kafkaProperties.getProperties() != null) {
            configs.putAll(kafkaProperties.getProperties());
        }

        return new KafkaAdmin(configs);
    }
    @Bean
    public AdminClient adminClient(KafkaAdmin admin) {
        // 从KafkaAdmin获取基础配置并添加可能需要的额外配置
        Map<String, Object> config = new HashMap<>(admin.getConfigurationProperties());

        // 确保安全配置被包含（某些版本可能需要显式添加）
        // 修复空指针异常：检查 getProperties() 是否为 null
        if (kafkaProperties.getProperties() != null) {
            config.putAll(kafkaProperties.getProperties());
        }

        // 添加AdminClient特有的配置（如有需要）
        config.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 30000);

        return AdminClient.create(config);
    }
}