package com.goodyear.xiot.system.api.operatorLog;

import java.lang.annotation.*;

/**
 * 一、使用方式：
 * 在要写入统一日志的controller接口类的方法上加OperatorLog注解，并输入"操作描述"并选择"操作类型"
 * 例：@OperatorLog(operation = "添加告警策略", operatorType = OperatorType.SYSTEM, recordParameter = false)
 * operation：操作名称，必填
 * operatorType：操作类型，非必填，默认OperatorType.SYSTEM 即 "系统管理"
 * recordParameter 是否记录请求参数和返回值，非必填，默认true
 *
 * 二、各微服务模块接入该统一日志的准备工作
 * 1.在自己的微服务pom文件中引入xiot-system-api依赖
 * <dependency>
 *     <groupId>com.goodyear</groupId>
 *     <artifactId>xiot-system-api</artifactId>
 *     <version>1.0-SNAPSHOT</version>
 * </dependency>
 *
 * 2.在自己的微服务主程序入口类上加ComponentScan注解
 * @ComponentScan(basePackages = {"com.goodyear.xiot.system.api.*","com.goodyear.xiot.alarm.srv.*"})
 * 注* 其中"com.goodyear.xiot.alarm.srv.*"替换为自己的微服务模块路径
 *
 * 3.在配置文件中增加配置：
 * spring:
 *   main:
 *     allow-bean-definition-overriding: true #当遇到同样名字的时候，是否允许覆盖注册
 *
 * 二、常见问题：
 * 1。微服务接入该统一日志后，如果启动报错：
 * Description:
 * The bean 'system.FeignClientSpecification' could not be registered. A bean with that name has already been defined and overriding is disabled.
 * 则可能是未加 步骤3的配置
 */
@Target({ ElementType.PARAMETER, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperatorLog {
    /**
     * 操作
     */
    public String operation() default "";

    /**
     * 操作类别（非必填，默认系统管理）
     */
    public OperatorType operatorType() default OperatorType.SYSTEM;

    /**
     * 是否记录请求参数和返回值(非必填，默认true)
     */
    public boolean recordParameter() default true;

    /**
     * 是否属于业务日志(非必填，默认false)
     */
    public boolean isBusiness() default false;
}
