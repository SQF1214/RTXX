package com.goodyear.xiot.gateway.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CommonResultTest {

    @Test
    void testSuccessWithData() {
        String testData = "test data";
        CommonResult<String> result = CommonResult.success(testData);
        
        assertNotNull(result);
        assertEquals(ResultCode.SUCCESS.getCode(), result.getCode());
        assertEquals(ResultCode.SUCCESS.getMsg(), result.getMsg());
        assertEquals(testData, result.getData());
    }

    @Test
    void testSuccessWithDataAndMessage() {
        String testData = "test data";
        String customMessage = "custom message";
        CommonResult<String> result = CommonResult.success(testData, customMessage);
        
        assertNotNull(result);
        assertEquals(ResultCode.SUCCESS.getCode(), result.getCode());
        assertEquals(customMessage, result.getMsg());
        assertEquals(testData, result.getData());
    }

    @Test
    void testFailedWithErrorCode() {
        CommonResult<Object> result = CommonResult.failed(ResultCode.FAILED);
        
        assertNotNull(result);
        assertEquals(ResultCode.FAILED.getCode(), result.getCode());
        assertEquals(ResultCode.FAILED.getMsg(), result.getMsg());
        assertNull(result.getData());
    }

    @Test
    void testFailedWithErrorCodeAndMessage() {
        String customMessage = "custom error message";
        CommonResult<Object> result = CommonResult.failed(ResultCode.FAILED, customMessage);
        
        assertNotNull(result);
        assertEquals(ResultCode.FAILED.getCode(), result.getCode());
        assertEquals(customMessage, result.getMsg());
        assertNull(result.getData());
    }

    @Test
    void testFailedWithMessage() {
        String customMessage = "custom error message";
        CommonResult<Object> result = CommonResult.failed(customMessage);
        
        assertNotNull(result);
        assertEquals(ResultCode.FAILED.getCode(), result.getCode());
        assertEquals(customMessage, result.getMsg());
        assertNull(result.getData());
    }

    @Test
    void testFailed() {
        CommonResult<Object> result = CommonResult.failed();
        
        assertNotNull(result);
        assertEquals(ResultCode.FAILED.getCode(), result.getCode());
        assertEquals(ResultCode.FAILED.getMsg(), result.getMsg());
        assertNull(result.getData());
    }

    @Test
    void testValidateFailed() {
        CommonResult<Object> result = CommonResult.validateFailed();
        
        assertNotNull(result);
        assertEquals(ResultCode.VALIDATE_FAILED.getCode(), result.getCode());
        assertEquals(ResultCode.VALIDATE_FAILED.getMsg(), result.getMsg());
        assertNull(result.getData());
    }

    @Test
    void testValidateFailedWithMessage() {
        String customMessage = "validation failed";
        CommonResult<Object> result = CommonResult.validateFailed(customMessage);
        
        assertNotNull(result);
        assertEquals(ResultCode.VALIDATE_FAILED.getCode(), result.getCode());
        assertEquals(customMessage, result.getMsg());
        assertNull(result.getData());
    }

    @Test
    void testUnauthorized() {
        String testData = "unauthorized data";
        CommonResult<String> result = CommonResult.unauthorized(testData);
        
        assertNotNull(result);
        assertEquals(ResultCode.UNAUTHORIZED.getCode(), result.getCode());
        assertEquals(ResultCode.UNAUTHORIZED.getMsg(), result.getMsg());
        assertEquals(testData, result.getData());
    }

    @Test
    void testForbidden() {
        String testData = "forbidden data";
        CommonResult<String> result = CommonResult.forbidden(testData);
        
        assertNotNull(result);
        assertEquals(ResultCode.FORBIDDEN.getCode(), result.getCode());
        assertEquals(ResultCode.FORBIDDEN.getMsg(), result.getMsg());
        assertEquals(testData, result.getData());
    }

    @Test
    void testGettersAndSetters() {
        CommonResult<String> result = new CommonResult<>();
        result.setCode(200L);
        result.setMsg("success");
        result.setData("test data");
        
        assertEquals(200L, result.getCode());
        assertEquals("success", result.getMsg());
        assertEquals("test data", result.getData());
    }
}