package com.goodyear.xiot.oauth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.actuate.autoconfigure.security.servlet.ManagementWebSecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @Author 肖扬
 * @Date 2021-11-02 11:17
 **/
@Slf4j
@ComponentScan(basePackages = {"com.goodyear.xiot.oauth.*","com.goodyear.xiot.system.api.*"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.goodyear.xiot.*"})
//@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
@SpringBootApplication(exclude = {
        DataSourceAutoConfiguration.class,
        ManagementWebSecurityAutoConfiguration.class,
        SecurityAutoConfiguration.class
})
@EnableScheduling
@EnableCaching
public class XiotOauthApplication {
    public static void main(String[] args) {

        log.info("XiotOauthApplication start");

        SpringApplication.run(XiotOauthApplication.class, args);
    }
}