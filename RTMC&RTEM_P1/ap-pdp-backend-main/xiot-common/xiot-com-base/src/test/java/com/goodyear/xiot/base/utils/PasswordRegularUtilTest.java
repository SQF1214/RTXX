package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordRegularUtilTest {

    @Test
    void testCheckStringWithValidPassword() {
        // 包含字母、数字和特殊字符的密码
        assertTrue(PasswordRegularUtil.checkString("fasd41^(324"));
        assertTrue(PasswordRegularUtil.checkString("fa413%^&*"));
        assertTrue(PasswordRegularUtil.checkString("&%fa413%^&*"));
        assertTrue(PasswordRegularUtil.checkString("password123456!@"));
    }

    @Test
    void testCheckStringWithInvalidPassword() {
        // 只包含字母
        assertFalse(PasswordRegularUtil.checkString("fasdagd"));
        
        // 只包含数字
        assertFalse(PasswordRegularUtil.checkString("41234123"));
        
        // 只包含特殊字符
        assertFalse(PasswordRegularUtil.checkString("#$%^&&*("));
        
        // 包含字母和特殊字符，但没有数字
        assertFalse(PasswordRegularUtil.checkString("fasd$$"));
        
        // 包含空格
        assertFalse(PasswordRegularUtil.checkString("fa sd"));
        
        // 包含数字和特殊字符，但没有字母
        assertFalse(PasswordRegularUtil.checkString("41234%%%"));
    }

    @Test
    void testCheckStringWithEmptyString() {
        assertFalse(PasswordRegularUtil.checkString(""));
    }

    @Test
    void testCheckStringWithNull() {
        // 当输入为null时，会抛出NullPointerException
        assertThrows(NullPointerException.class, () -> {
            PasswordRegularUtil.checkString(null);
        });
    }

    @Test
    void testCheckStringWithSingleCharacterTypes() {
        // 单个字母
        assertFalse(PasswordRegularUtil.checkString("a"));
        
        // 单个数字
        assertFalse(PasswordRegularUtil.checkString("1"));
        
        // 单个特殊字符
        assertFalse(PasswordRegularUtil.checkString("@"));
    }
}