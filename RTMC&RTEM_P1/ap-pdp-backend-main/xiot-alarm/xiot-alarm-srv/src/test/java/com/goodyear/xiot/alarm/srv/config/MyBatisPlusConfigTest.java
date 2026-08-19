package com.goodyear.xiot.alarm.srv.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.baomidou.mybatisplus.extension.toolkit.JdbcUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MyBatisPlusConfigTest {

    private MyBatisPlusConfig myBatisPlusConfig;

    @BeforeEach
    void setUp() {
        myBatisPlusConfig = new MyBatisPlusConfig();
    }

    @Test
    void testTableNameHandlerMapIsInitialized() {
        // 执行测试
        Map<String, com.baomidou.mybatisplus.extension.plugins.handler.TableNameHandler> tableNameHandlerMap = MyBatisPlusConfig.TABLE_NAME_HANDLER_MAP;

        // 验证结果
        assertNotNull(tableNameHandlerMap);
    }

    @Test
    void testMybatisInterceptor() {
        // 准备测试数据
        myBatisPlusConfig.setUrl("jdbc:mysql://localhost:3306/testdb"); //NOSONAR

        // 执行测试
        MybatisPlusInterceptor interceptor = myBatisPlusConfig.mybatisInterceptor();

        // 验证结果
        assertNotNull(interceptor);
        assertEquals(2, interceptor.getInterceptors().size()); // TenantLineInnerInterceptor, PaginationInnerInterceptor

        boolean hasTenantLineInterceptor = false;
        boolean hasPaginationInterceptor = false;

        for (Object innerInterceptor : interceptor.getInterceptors()) {
            if (innerInterceptor instanceof TenantLineInnerInterceptor) {
                hasTenantLineInterceptor = true;
            } else if (innerInterceptor instanceof PaginationInnerInterceptor) {
                hasPaginationInterceptor = true;
            }
        }

        assertTrue(hasTenantLineInterceptor);
        assertTrue(hasPaginationInterceptor);
    }
}