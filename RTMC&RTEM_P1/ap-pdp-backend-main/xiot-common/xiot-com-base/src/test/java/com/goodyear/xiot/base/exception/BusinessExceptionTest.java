package com.goodyear.xiot.base.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BusinessExceptionTest {

    @Test
    void testDefaultConstructor() {
        // 执行测试
        BusinessException exception = new BusinessException();
        
        // 验证结果
        assertNotNull(exception);
        assertNull(exception.getErrCode());
    }

    @Test
    void testConstructorWithErrorCode() {
        // 执行测试
        BusinessException exception = new BusinessException(ErrorCodeEnum.GERR_00000001);
        
        // 验证结果
        assertNotNull(exception);
        assertEquals(ErrorCodeEnum.GERR_00000001, exception.getErrCode());
        assertEquals(ErrorCodeEnum.GERR_00000001.toString(), exception.getMessage());
    }

    @Test
    void testSetAndGetErrCode() {
        // 准备测试数据
        BusinessException exception = new BusinessException();
        
        // 执行测试
        exception.setErrCode(ErrorCodeEnum.SYS_ERR);
        
        // 验证结果
        assertEquals(ErrorCodeEnum.SYS_ERR, exception.getErrCode());
    }
}