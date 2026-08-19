package com.goodyear.xiot.alarm.srv.config;

import com.goodyear.xiot.alarm.srv.interceptor.BizContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MyBatisPlusTenantHandlerTest {

    private MyBatisPlusTenantHandler tenantHandler;

    @BeforeEach
    void setUp() {
        tenantHandler = new MyBatisPlusTenantHandler();
    }

    @Test
    void testGetTenantIdColumn() {
        // 执行测试
        String result = tenantHandler.getTenantIdColumn();

        // 验证结果
        assertNotNull(result);
        assertEquals("tenant_id", result);
    }

    @Test
    void testIgnoreTableWithIgnoredTable() {
        // 测试应该被忽略的表
        List<String> ignoredTables = new ArrayList<>();
        ignoredTables.add("alarm_configuration");
        ignoredTables.add("alarm_control");
        ignoredTables.add("alarm_log");
        ignoredTables.add("alarm_failure_mode");

        for (String tableName : ignoredTables) {
            // 执行测试
            boolean result = tenantHandler.ignoreTable(tableName);

            // 验证结果
            assertTrue(result, "Table " + tableName + " should be ignored");
        }
    }

    @Test
    void testIgnoreTableWithNonIgnoredTable() {
        // 测试不应该被忽略的表
        String tableName = "some_other_table";

        // 执行测试
        boolean result = tenantHandler.ignoreTable(tableName);

        // 验证结果
        assertFalse(result, "Table " + tableName + " should not be ignored");
    }
}