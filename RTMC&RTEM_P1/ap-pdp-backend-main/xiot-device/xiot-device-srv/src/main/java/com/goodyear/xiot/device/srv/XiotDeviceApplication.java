package com.goodyear.xiot.device.srv;

import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDeviceApplication
 * @package: com.goodyear.xiot.device.srv
 * @author: fred
 * @date: 2021/11/16 14:13
 */
@EnableFeignClients(basePackages = "com.goodyear.xiot.*")
@EnableDiscoveryClient
@EnableTransactionManagement
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT30S")
// 会影响springboottest中的排除监听器
@ComponentScan(basePackages = {"com.goodyear.xiot.system.api.*","com.goodyear.xiot.device.*"})
public class XiotDeviceApplication {
    public static void main(String[] args) {

        SpringApplication.run(XiotDeviceApplication.class, args);
    }
}
