package com.goodyear.xiot.device.srv.config.datasource;

import java.lang.annotation.*;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/4/11 17:40
 * 多数据源事务注解
 **/
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
public @interface DataSourceTransactional {
    /**
     * 事务管理器数组
     */
    String[] transactionManagers();
}
