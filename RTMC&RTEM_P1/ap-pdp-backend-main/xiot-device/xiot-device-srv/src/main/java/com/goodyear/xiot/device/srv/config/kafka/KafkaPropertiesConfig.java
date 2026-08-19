package com.goodyear.xiot.device.srv.config.kafka;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "spring.kafka")
@Data
public class KafkaPropertiesConfig {
    private String bootstrapServers;
    private Map<String, String> properties;
    private Producer producer;
    private Consumer consumer;

    @Data
    public static class Producer {
        private Integer retries;
        private Integer batchSize;
        private Long bufferMemory;
        private String keySerializer;
        private String valueSerializer;
        private Map<String, String> properties;
    }

    @Data
    public static class Consumer {
        private String groupId;
        private Boolean enableAutoCommit;
        private String autoCommitInterval;
        private String autoOffsetReset;
        private String keyDeserializer;
        private String valueDeserializer;
        private Map<String, String> properties;
    }
}
