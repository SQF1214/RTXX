package com.goodyear.xiot.base.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ErrorCodeEnumTest {

    @Test
    void testGetCode() {
        // 执行测试
        String code = ErrorCodeEnum.GERR_00000001.getCode();
        
        // 验证结果
        assertEquals("0001", code);
    }

    @Test
    void testGetMsg() {
        // 执行测试
        String msg = ErrorCodeEnum.GERR_00000001.getMsg();
        
        // 验证结果
        assertEquals("未知错误", msg);
    }

    @Test
    void testSetCode() {
        // 执行测试
        ErrorCodeEnum result = ErrorCodeEnum.GERR_00000001.setCode("9999");
        
        // 验证结果
        assertEquals("9999", result.getCode());
        assertEquals(ErrorCodeEnum.GERR_00000001, result);
    }

    @Test
    void testSetMsg() {
        // 执行测试
        ErrorCodeEnum result = ErrorCodeEnum.GERR_00000001.setMsg("新消息");
        
        // 验证结果
        assertEquals("新消息", result.getMsg());
        assertEquals(ErrorCodeEnum.GERR_00000001, result);
    }

    @Test
    void testGetEnum() {
        // 执行测试
        ErrorCodeEnum result = ErrorCodeEnum.getEnum(1);
        
        // 验证结果
        assertNull(result); // 因为没有code为1的枚举值
    }

    @Test
    void testCodeMethod() {
        // 执行测试
        String code = ErrorCodeEnum.GERR_00000001.code();
        
        // 验证结果
        assertEquals("0001", code);
    }

    @Test
    void testMsgMethod() {
        // 执行测试
        String msg = ErrorCodeEnum.GERR_00000001.msg();
        
        // 验证结果
        assertEquals("未知错误", msg);
    }
}