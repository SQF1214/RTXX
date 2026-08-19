package com.goodyear.xiot.alarm.srv.config;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class DataSourceConfigTest {

    @Test
    void testDataSourceConfigClassExists() {
        // 测试类是否存在
        DataSourceConfig dataSourceConfig = new DataSourceConfig();
        assertNotNull(dataSourceConfig);
    }

    @Test
    void testSqlSessionFactoryMethodExists() throws Exception {
        // 测试方法是否存在
        Method method = DataSourceConfig.class.getMethod("sqlSessionFactory", javax.sql.DataSource.class);
        assertNotNull(method);
    }
}