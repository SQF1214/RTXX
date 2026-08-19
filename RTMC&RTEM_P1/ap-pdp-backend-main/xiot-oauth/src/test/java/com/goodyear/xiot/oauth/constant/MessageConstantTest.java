package com.goodyear.xiot.oauth.constant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MessageConstantTest {

    @Test
    void testMessageConstantValues() {
        assertEquals(",", MessageConstant.SPLIT_COMMA);
        assertEquals("登录成功!", MessageConstant.LOGIN_SUCCESS);
        assertEquals("用户名或密码错误!", MessageConstant.USERNAME_PASS_ERROR);
        assertEquals("该账户的登录凭证已过期，请重新登录!", MessageConstant.CREDENTIALS_EXPIRED);
        assertEquals("该账户已被禁用，请联系管理员!", MessageConstant.ACCOUNT_DISABLED);
        assertEquals("该账号已被锁定，请联系管理员!", MessageConstant.ACCOUNT_LOCKED);
        assertEquals("该账号已过期，请联系管理员!", MessageConstant.ACCOUNT_EXPIRED);
        assertEquals("没有访问权限，请联系管理员!", MessageConstant.PERMISSION_DENIED);
        assertEquals("未找到客户端!", MessageConstant.NOT_FOUND_CLIENT);
    }
}