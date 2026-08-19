package com.goodyear.xiot.system.srv.web.frontend.base.utils;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import org.junit.Test;
import static org.junit.Assert.*;

public class RUtilsTest {

    @Test
    public void testNotLogin() {
        R result = RUtils.notLogin();
        assertNotNull(result);
        assertEquals(SystemErrorCodeEnum.SYSTEM_USER_NOTLOGIN.getCode(), result.getCode());
        assertEquals(SystemErrorCodeEnum.SYSTEM_USER_NOTLOGIN.getMsg(), result.getMsg());
    }

    @Test
    public void testTimeout() {
        R result = RUtils.timeout();
        assertNotNull(result);
        assertEquals(SystemErrorCodeEnum.SYSTEM_USER_LOGINTIMEOUT.getCode(), result.getCode());
        assertEquals(SystemErrorCodeEnum.SYSTEM_USER_LOGINTIMEOUT.getMsg(), result.getMsg());
    }

    @Test
    public void testCheckResultsWithIntAndOperaType() {
        // 测试成功情况
        R result1 = RUtils.checkResults(1, RUtils.OperaType.insert);
        assertNotNull(result1);
        assertEquals(R.SUCCESS, result1.getCode());
        assertEquals("添加成功", result1.getMsg());

        // 测试失败情况
        R result2 = RUtils.checkResults(0, RUtils.OperaType.update);
        assertNotNull(result2);
        assertEquals(R.FAIL, result2.getCode());
        assertEquals("更新失败", result2.getMsg());
    }

    @Test
    public void testCheckResultsWithBooleanAndOperaType() {
        // 测试成功情况
        R result1 = RUtils.checkResults(true, RUtils.OperaType.delete);
        assertNotNull(result1);
        assertEquals(R.SUCCESS, result1.getCode());
        assertEquals("删除成功", result1.getMsg());

        // 测试失败情况
        R result2 = RUtils.checkResults(false, RUtils.OperaType.execute);
        assertNotNull(result2);
        assertEquals(R.FAIL, result2.getCode());
        assertEquals("处理失败", result2.getMsg());
    }

    @Test
    public void testCheckResultsWithIntMsgAndData() {
        // 测试成功情况
        String data = "test data";
        R<String> result1 = RUtils.checkResults(1, "操作成功", "操作失败", data);
        assertNotNull(result1);
        assertEquals(R.SUCCESS, result1.getCode());
        assertEquals("操作成功", result1.getMsg());
        assertEquals(data, result1.getData());

        // 测试失败情况
        R<String> result2 = RUtils.checkResults(0, "操作成功", "操作失败", data);
        assertNotNull(result2);
        assertEquals(R.FAIL, result2.getCode());
        assertEquals("操作失败", result2.getMsg());
        assertEquals(data, result2.getData());
    }
}