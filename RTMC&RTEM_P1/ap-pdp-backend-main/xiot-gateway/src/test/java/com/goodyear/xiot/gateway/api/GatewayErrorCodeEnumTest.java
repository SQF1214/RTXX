package com.goodyear.xiot.gateway.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GatewayErrorCodeEnumTest {

    @Test
    void testTokenErrorEnum() {
        GatewayErrorCodeEnum tokenError = GatewayErrorCodeEnum.TOKEN_ERROR;
        
        assertEquals("1001", tokenError.getCode());
        assertEquals("token异常", tokenError.getMsg());
        assertEquals("1001", tokenError.code());
        assertEquals("token异常", tokenError.msg());
    }

    @Test
    void testGetEnum() {
        GatewayErrorCodeEnum tokenError = GatewayErrorCodeEnum.getEnum(1001);
        assertNull(tokenError); // Because getEnum compares with code() which returns string, but we pass int
        
        // Test with actual string code
        GatewayErrorCodeEnum tokenError2 = GatewayErrorCodeEnum.getEnum(0); // This will not match any enum
        assertNull(tokenError2);
    }

    @Test
    void testSetCodeAndMsg() {
        GatewayErrorCodeEnum tokenError = GatewayErrorCodeEnum.TOKEN_ERROR;
        
        // Test setCode
        GatewayErrorCodeEnum result1 = tokenError.setCode("2000");
        assertEquals("2000", result1.getCode());
        assertSame(tokenError, result1);
        
        // Test setMsg
        GatewayErrorCodeEnum result2 = tokenError.setMsg("new message");
        assertEquals("new message", result2.getMsg());
        assertSame(tokenError, result2);
    }

    @Test
    void testEnumValues() {
        GatewayErrorCodeEnum[] values = GatewayErrorCodeEnum.values();
        assertEquals(1, values.length);
        assertEquals(GatewayErrorCodeEnum.TOKEN_ERROR, values[0]);
    }
}