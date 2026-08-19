//package com.goodyear.xiot.device.srv.config.kafka;
//
//import lombok.RequiredArgsConstructor;
//import org.apache.kafka.clients.consumer.ConsumerConfig;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.kafka.annotation.EnableKafka;
//import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
//import org.springframework.kafka.core.ConsumerFactory;
//import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
//import org.springframework.kafka.listener.ContainerProperties;
//
//import java.util.HashMap;
//import java.util.Map;
//
//@Configuration
//@EnableKafka
//@RequiredArgsConstructor
//public class KafkaConsumerConfig {
//
//    private final KafkaPropertiesConfig kafkaProperties;
//
//    @Bean
//    public ConsumerFactory<String, String> consumerFactory() {
//        Map<String, Object> props = new HashMap<>();
//
//        // 基础配置
//        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
//                kafkaProperties.getBootstrapServers());
//        props.put(ConsumerConfig.GROUP_ID_CONFIG,
//                kafkaProperties.getConsumer().getGroupId());
//        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
//                kafkaProperties.getConsumer().getKeyDeserializer());
//        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
//                kafkaProperties.getConsumer().getValueDeserializer());
//        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
//                kafkaProperties.getConsumer().getEnableAutoCommit());
//        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
//                kafkaProperties.getConsumer().getAutoOffsetReset());
//
//        // 消费者特有属性
//        kafkaProperties.getConsumer().getProperties()
//                .forEach(props::put);
//
//        // 安全配置
//        props.putAll(kafkaProperties.getProperties());
//
//        return new DefaultKafkaConsumerFactory<>(props);
//    }
//
//    @Bean
//    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory() {
//        ConcurrentKafkaListenerContainerFactory<String, String> factory =
//                new ConcurrentKafkaListenerContainerFactory<>();
//        factory.setConsumerFactory(consumerFactory());
//
//        // 配置手动提交
//        if (Boolean.FALSE.equals(kafkaProperties.getConsumer().getEnableAutoCommit())) {
//            factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
//        }
//
//        return factory;
//    }
//}