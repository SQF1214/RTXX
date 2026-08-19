//package com.goodyear.xiot.oauth.api;
//
//import com.goodyear.xiot.oauth.api.ResultCode;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//@SpringBootTest
//public class ResultCodeTest {
//
//    @Test
//    public void testSuccess() {
//        ResultCode resultCode = ResultCode.SUCCESS;
//        assertEquals(200, resultCode.getCode());
//        assertEquals("操作成功", resultCode.getMessage());
//    }
//
//    @Test
//    public void testFailed() {
//        ResultCode resultCode = ResultCode.FAILED;
//        assertEquals(500, resultCode.getCode());
//        assertEquals("操作失败", resultCode.getMessage());
//    }
//
//    @Test
//    public void testValidateFailed() {
//        ResultCode resultCode = ResultCode.VALIDATE_FAILED;
//        assertEquals(404, resultCode.getCode());
//        assertEquals("参数检验失败", resultCode.getMessage());
//    }
//
//    @Test
//    public void testUnauthorized() {
//        ResultCode resultCode = ResultCode.UNAUTHORIZED;
//        assertEquals(401, resultCode.getCode());
//        assertEquals("暂未登录或token已经过期", resultCode.getMessage());
//    }
//
//    @Test
//    public void testRefreshTokenFailed() {
//        ResultCode resultCode = ResultCode.REFRESH_TOKEN_FAILED;
//        assertEquals(402, resultCode.getCode());
//        assertEquals("刷新token失败", resultCode.getMessage());
//    }
//
//    @Test
//    public void testForbidden() {
//        ResultCode resultCode = ResultCode.FORBIDDEN;
//        assertEquals(403, resultCode.getCode());
//        assertEquals("没有相关权限", resultCode.getMessage());
//    }
//
//    @Test
//    public void testGetCode() {
//        assertEquals(200, ResultCode.SUCCESS.getCode());
//        assertEquals(500, ResultCode.FAILED.getCode());
//        assertEquals(404, ResultCode.VALIDATE_FAILED.getCode());
//        assertEquals(401, ResultCode.UNAUTHORIZED.getCode());
//        assertEquals(402, ResultCode.REFRESH_TOKEN_FAILED.getCode());
//        assertEquals(403, ResultCode.FORBIDDEN.getCode());
//    }
//
//    @Test
//    public void testGetMessage() {
//        assertEquals("操作成功", ResultCode.SUCCESS.getMessage());
//        assertEquals("操作失败", ResultCode.FAILED.getMessage());
//        assertEquals("参数检验失败", ResultCode.VALIDATE_FAILED.getMessage());
//        assertEquals("暂未登录或token已经过期", ResultCode.UNAUTHORIZED.getMessage());
//        assertEquals("刷新token失败", ResultCode.REFRESH_TOKEN_FAILED.getMessage());
//        assertEquals("没有相关权限", ResultCode.FORBIDDEN.getMessage());
//    }
//}