package com.goodyear.xiot.gateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @Author 肖扬
 * @Date 2021-11-02 11:17
 **/
@Slf4j
@EnableDiscoveryClient
@SpringBootApplication
@EnableScheduling
public class XiotGatewayApplication {
    public static void main(String[] args) {
        log.info("XiotGatewayApplication start");
        SpringApplication.run(XiotGatewayApplication.class, args);
    }
}