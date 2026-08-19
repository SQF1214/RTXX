package com.goodyear.xiot.alarm.srv;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @Author 肖扬
 * @Date 2021-11-02 11:17
 **/
@Slf4j
@ComponentScan(basePackages = {"com.goodyear.xiot.system.api.*","com.goodyear.xiot.alarm.srv.*"})
@EnableFeignClients(basePackages = {"com.goodyear.xiot.*"})
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
@EnableScheduling
@MapperScan("com.goodyear.xiot.alarm.srv.mapper")
public class XiotAlarmApplication {
    public static void main(String[] args) {
        log.info("XiotAlarmApplication start");

        SpringApplication.run(XiotAlarmApplication.class, args);

        //这里设置一下TLS，解决切换为k8s环境后，向siddhi发请求 经常报"java.net.SocketException: Connection reset"的问题
        System.setProperty("https.protocols", "TLSv1.2");
    }
}
