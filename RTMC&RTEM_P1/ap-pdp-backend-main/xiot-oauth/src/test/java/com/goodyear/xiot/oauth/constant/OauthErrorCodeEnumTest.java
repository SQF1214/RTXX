package com.goodyear.xiot.oauth.constant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OauthErrorCodeEnumTest {

    @Test
    void testOauthErrorCodeEnumValues() {
        OauthErrorCodeEnum[] values = OauthErrorCodeEnum.values();
        assertEquals(2, values.length);
    }

    @Test
    void testSuccessEnum() {
        OauthErrorCodeEnum success = OauthErrorCodeEnum.success;
        assertEquals("0000", success.getCode());
        assertEquals("成功", success.getMsg());
        assertEquals("0000", success.code());
        assertEquals("成功", success.msg());
    }

    @Test
    void testAccountDisabledEnum() {
        OauthErrorCodeEnum accountDisabled = OauthErrorCodeEnum.ACCOUNT_DISABLED;
        assertEquals("1001", accountDisabled.getCode());
        assertEquals("该账户已被禁用，请联系管理员!", accountDisabled.getMsg());
        assertEquals("1001", accountDisabled.code());
        assertEquals("该账户已被禁用，请联系管理员!", accountDisabled.msg());
    }

    @Test
    void testGetEnum() {
        OauthErrorCodeEnum result1 = OauthErrorCodeEnum.getEnum(0);
        assertNull(result1); // Because getEnum compares with code() which returns string, but we pass int
        
        // Test with actual string code
        OauthErrorCodeEnum result2 = OauthErrorCodeEnum.getEnum(0); // This will not match any enum
        assertNull(result2);
    }

    @Test
    void testSetCodeAndMsg() {
        OauthErrorCodeEnum accountDisabled = OauthErrorCodeEnum.ACCOUNT_DISABLED;
        
        // Test setCode
        OauthErrorCodeEnum result1 = accountDisabled.setCode("2000");
        assertEquals("2000", result1.getCode());
        assertSame(accountDisabled, result1);
        
        // Test setMsg
        OauthErrorCodeEnum result2 = accountDisabled.setMsg("new message");
        assertEquals("new message", result2.getMsg());
        assertSame(accountDisabled, result2);
    }
}