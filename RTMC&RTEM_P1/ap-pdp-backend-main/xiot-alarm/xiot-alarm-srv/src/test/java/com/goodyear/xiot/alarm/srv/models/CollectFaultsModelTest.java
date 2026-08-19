package com.goodyear.xiot.alarm.srv.models;

import org.junit.jupiter.api.Test;
import java.util.Date;
import static org.junit.jupiter.api.Assertions.*;

class CollectFaultsModelTest {

    @Test
    void testGetAndSetLastTime() {
        // 准备测试数据
        CollectFaultsModel model = new CollectFaultsModel();
        Date date = new Date();

        // 执行测试
        model.setLastTime(date);

        // 验证结果
        assertEquals(date, model.getLastTime());
    }

    @Test
    void testGetAndSetValue() {
        // 准备测试数据
        CollectFaultsModel model = new CollectFaultsModel();
        String value = "test value";

        // 执行测试
        model.setValue(value);

        // 验证结果
        assertEquals(value, model.getValue());
    }

    @Test
    void testToString() {
        // 准备测试数据
        CollectFaultsModel model = new CollectFaultsModel();
        Date date = new Date();
        model.setLastTime(date);
        model.setValue("test value");

        // 执行测试
        String result = model.toString();

        // 验证结果
        assertNotNull(result);
        assertTrue(result.contains("CollectFaultsModel"));
        assertTrue(result.contains("test value"));
    }
}