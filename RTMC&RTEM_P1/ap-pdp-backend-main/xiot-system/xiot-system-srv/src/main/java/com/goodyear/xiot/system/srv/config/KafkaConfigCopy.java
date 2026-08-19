//package com.goodyear.xiot.system.srv.config;
//
//import org.apache.kafka.clients.admin.AdminClient;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.kafka.core.KafkaAdmin;
//
//import javax.annotation.Resource;
//import java.util.HashMap;
//import java.util.Map;
//
///**
// * @author 余卫青
// * @version 1.0.0
// * @date 2023/12/6 9:35
// **/
//@Configuration
//public class KafkaConfig {
//    @Resource
//    private KafkaAdmin admin;
//
//    @Bean
//    public AdminClient adminClient() {
//        Map<String, Object> config = new HashMap<>(this.admin.getConfigurationProperties());
//        return AdminClient.create(config);
//    }
//}
