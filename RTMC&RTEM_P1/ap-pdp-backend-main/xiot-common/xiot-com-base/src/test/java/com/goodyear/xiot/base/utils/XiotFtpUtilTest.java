package com.goodyear.xiot.base.utils;

import org.junit.Test;
import static org.junit.Assert.*;

public class XiotFtpUtilTest {

    @Test
    public void testConstructor() {
        // 测试构造函数
        XiotFtpUtil ftpUtil = new XiotFtpUtil("ftp.example.com", "user", "password", 21);
        
        // 验证对象创建成功
        assertNotNull(ftpUtil);
    }

    @Test
    public void testConstructorWithNullValues() {
        // 测试使用null值的构造函数（除了端口号）
        XiotFtpUtil ftpUtil = new XiotFtpUtil(null, null, null, 21);
        
        // 验证对象创建成功
        assertNotNull(ftpUtil);
    }

    @Test
    public void testClassExists() {
        // 验证类存在
        assertNotNull(XiotFtpUtil.class);
    }
}