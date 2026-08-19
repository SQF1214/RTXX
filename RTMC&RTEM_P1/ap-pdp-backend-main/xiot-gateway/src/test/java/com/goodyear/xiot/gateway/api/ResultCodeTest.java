package com.goodyear.xiot.gateway.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResultCodeTest {

    @Test
    void testResultCodeValues() {
        ResultCode[] values = ResultCode.values();
        assertEquals(6, values.length);
    }

    @Test
    void testSuccess() {
        assertEquals(200, ResultCode.SUCCESS.getCode());
        assertEquals("操作成功", ResultCode.SUCCESS.getMsg());
    }

    @Test
    void testFailed() {
        assertEquals(500, ResultCode.FAILED.getCode());
        assertEquals("操作失败", ResultCode.FAILED.getMsg());
    }

    @Test
    void testValidateFailed() {
        assertEquals(404, ResultCode.VALIDATE_FAILED.getCode());
        assertEquals("参数检验失败", ResultCode.VALIDATE_FAILED.getMsg());
    }

    @Test
    void testUnauthorized() {
        assertEquals(401, ResultCode.UNAUTHORIZED.getCode());
        assertEquals("暂未登录或token已经过期", ResultCode.UNAUTHORIZED.getMsg());
    }

    @Test
    void testForbidden() {
        assertEquals(403, ResultCode.FORBIDDEN.getCode());
        assertEquals("没有相关权限", ResultCode.FORBIDDEN.getMsg());
    }

    @Test
    void testLimited() {
        assertEquals(402, ResultCode.LIMITED.getCode());
        assertEquals("访问频率过高，请稍后重试", ResultCode.LIMITED.getMsg());
    }
}