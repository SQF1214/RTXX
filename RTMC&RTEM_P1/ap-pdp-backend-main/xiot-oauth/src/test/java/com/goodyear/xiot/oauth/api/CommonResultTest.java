//package com.goodyear.xiot.oauth.api;
//
//import com.goodyear.xiot.oauth.api.CommonResult;
//import com.goodyear.xiot.oauth.api.ResultCode;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//@SpringBootTest
//public class CommonResultTest {
//
//    @Test
//    public void testSuccessWithData() {
//        String data = "test data";
//        CommonResult<String> result = CommonResult.success(data);
//
//        assertEquals(ResultCode.SUCCESS.getCode(), result.getCode());
//        assertEquals(ResultCode.SUCCESS.getMessage(), result.getMessage());
//        assertEquals(data, result.getData());
//    }
//
//    @Test
//    public void testSuccessWithDataAndMessage() {
//        String data = "test data";
//        String message = "custom message";
//        CommonResult<String> result = CommonResult.success(data, message);
//
//        assertEquals(ResultCode.SUCCESS.getCode(), result.getCode());
//        assertEquals(message, result.getMessage());
//        assertEquals(data, result.getData());
//    }
//
//    @Test
//    public void testFailedWithErrorCode() {
//        CommonResult<Object> result = CommonResult.failed(ResultCode.FAILED);
//
//        assertEquals(ResultCode.FAILED.getCode(), result.getCode());
//        assertEquals(ResultCode.FAILED.getMessage(), result.getMessage());
//        assertNull(result.getData());
//    }
//
//    @Test
//    public void testFailedWithErrorCodeAndMessage() {
//        String message = "custom error";
//        CommonResult<Object> result = CommonResult.failed(ResultCode.FAILED, message);
//
//        assertEquals(ResultCode.FAILED.getCode(), result.getCode());
//        assertEquals(message, result.getMessage());
//        assertNull(result.getData());
//    }
//
//    @Test
//    public void testFailedWithCodeAndMessage() {
//        long code = 999;
//        String message = "custom error";
//        CommonResult<Object> result = CommonResult.failed(code, message);
//
//        assertEquals(code, result.getCode());
//        assertEquals(message, result.getMessage());
//        assertNull(result.getData());
//    }
//
//    @Test
//    public void testFailedWithMessage() {
//        String message = "custom error";
//        CommonResult<Object> result = CommonResult.failed(message);
//
//        assertEquals(ResultCode.FAILED.getCode(), result.getCode());
//        assertEquals(message, result.getMessage());
//        assertNull(result.getData());
//    }
//
//    @Test
//    public void testFailed() {
//        CommonResult<Object> result = CommonResult.failed();
//
//        assertEquals(ResultCode.FAILED.getCode(), result.getCode());
//        assertEquals(ResultCode.FAILED.getMessage(), result.getMessage());
//        assertNull(result.getData());
//    }
//
//    @Test
//    public void testValidateFailed() {
//        CommonResult<Object> result = CommonResult.validateFailed();
//
//        assertEquals(ResultCode.VALIDATE_FAILED.getCode(), result.getCode());
//        assertEquals(ResultCode.VALIDATE_FAILED.getMessage(), result.getMessage());
//        assertNull(result.getData());
//    }
//
//    @Test
//    public void testValidateFailedWithMessage() {
//        String message = "validation error";
//        CommonResult<Object> result = CommonResult.validateFailed(message);
//
//        assertEquals(ResultCode.VALIDATE_FAILED.getCode(), result.getCode());
//        assertEquals(message, result.getMessage());
//        assertNull(result.getData());
//    }
//
//    @Test
//    public void testUnauthorized() {
//        String data = "unauthorized data";
//        CommonResult<String> result = CommonResult.unauthorized(data);
//
//        assertEquals(ResultCode.UNAUTHORIZED.getCode(), result.getCode());
//        assertEquals(ResultCode.UNAUTHORIZED.getMessage(), result.getMessage());
//        assertEquals(data, result.getData());
//    }
//
//    @Test
//    public void testForbidden() {
//        String data = "forbidden data";
//        CommonResult<String> result = CommonResult.forbidden(data);
//
//        assertEquals(ResultCode.FORBIDDEN.getCode(), result.getCode());
//        assertEquals(ResultCode.FORBIDDEN.getMessage(), result.getMessage());
//        assertEquals(data, result.getData());
//    }
//
//    @Test
//    public void testGettersAndSetters() {
//        CommonResult<String> result = new CommonResult<>();
//        long code = 200;
//        String message = "OK";
//        String data = "data";
//
//        result.setCode(code);
//        result.setMessage(message);
//        result.setData(data);
//
//        assertEquals(code, result.getCode());
//        assertEquals(message, result.getMessage());
//        assertEquals(data, result.getData());
//    }
//}