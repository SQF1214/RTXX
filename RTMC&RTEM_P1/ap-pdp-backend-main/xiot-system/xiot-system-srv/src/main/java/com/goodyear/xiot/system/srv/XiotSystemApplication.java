package com.goodyear.xiot.system.srv;


import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.logging.LogFactory;
import org.apache.ibatis.logging.stdout.StdOutImpl;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @Author 肖扬
 * @Date 2021-11-02 11:17
 **/
@Slf4j
@EnableFeignClients(basePackages = {"com.goodyear.xiot.device.api.service"})
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
@EnableScheduling
@EnableAsync
public class XiotSystemApplication {
    public static void main(String[] args) {

        log.info("XiotSystemApplication start");
        //打印sql日志
        LogFactory.useCustomLogging(StdOutImpl.class);
        SpringApplication.run(XiotSystemApplication.class, args);
        log.info("system-服务启动成功");
    }
}