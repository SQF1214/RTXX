package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AESUtilsTest {

    private static final String TEST_KEY = "qwertyuiopasdfgh";
    private static final String TEST_DATA = "This is a test message for encryption and decryption";

    @Test
    @DisplayName("测试AES加密和解密")
    public void testAESEncryptAndDecrypt() throws Exception {
        // 执行加密
        String encrypted = AESUtils.AESencrypt(TEST_DATA, TEST_KEY);
        assertNotNull(encrypted);
        assertNotEquals(TEST_DATA, encrypted);
        
        // 执行解密
        String decrypted = AESUtils.AESdecrypt(encrypted, TEST_KEY);
        assertEquals(TEST_DATA, decrypted);
    }


    @Test
    public void testAESencryptWithDifferentKeys() throws Exception {
        String key1 = "qwertyuiopasdfgh";
        String key2 = "hgfdsapoiuytrewq";

        // 使用不同的密钥加密相同的数据
        String encrypted1 = AESUtils.AESencrypt(TEST_DATA, key1);
        String encrypted2 = AESUtils.AESencrypt(TEST_DATA, key2);

        // 验证使用不同密钥加密的结果不同
        assertNotEquals(encrypted1, encrypted2);
    }


    @DisplayName("测试AES加密和解密中文内容")
    public void testAESEncryptAndDecryptChinese() throws Exception {
        String chineseData = "这是一个用于测试加密解密的中文消息";
        
        // 执行加密
        String encrypted = AESUtils.AESencrypt(chineseData, TEST_KEY);
        assertNotNull(encrypted);
        assertNotEquals(chineseData, encrypted);
        
        // 执行解密
        String decrypted = AESUtils.AESdecrypt(encrypted, TEST_KEY);
        assertEquals(chineseData, decrypted);
    }

    @Test
    @DisplayName("测试空字符串加密和解密")
    public void testAESEncryptAndDecryptEmptyString() throws Exception {
        String emptyData = "";
        
        // 执行加密
        String encrypted = AESUtils.AESencrypt(emptyData, TEST_KEY);
        assertNotNull(encrypted);
        
        // 执行解密
        String decrypted = AESUtils.AESdecrypt(encrypted, TEST_KEY);
        assertEquals(emptyData, decrypted);
    }

    @Test
    @DisplayName("测试特殊字符加密和解密")
    public void testAESEncryptAndDecryptSpecialChars() throws Exception {
        String specialData = "!@#$%^&*()_+-=[]{}|;':\",./<>?";
        
        // 执行加密
        String encrypted = AESUtils.AESencrypt(specialData, TEST_KEY);
        assertNotNull(encrypted);
        assertNotEquals(specialData, encrypted);
        
        // 执行解密
        String decrypted = AESUtils.AESdecrypt(encrypted, TEST_KEY);
        assertEquals(specialData, decrypted);
    }

    @Test
    @DisplayName("测试使用不同密钥解密")
    public void testDecryptWithDifferentKey() throws Exception {
        String data = "Test data";
        String key1 = "qwertyuiopasdfgh";
        String key2 = "hgfdsapoiuytrewq";
        
        // 使用key1加密
        String encrypted = AESUtils.AESencrypt(data, key1);
        assertNotNull(encrypted);
        
        // 使用key2解密应该失败或产生不同结果
        // 使用assertThrows来捕获预期的异常
        assertThrows(Exception.class, () -> {
            String decrypted = AESUtils.AESdecrypt(encrypted, key2);
            assertNotEquals(data, decrypted);
        });
    }

    @Test
    @DisplayName("测试无效密钥长度")
    public void testInvalidKeyLength() {
        String data = "Test data";
        String invalidKey = "short"; // 短密钥
        
        // 应该抛出异常
        assertThrows(Exception.class, () -> {
            AESUtils.AESencrypt(data, invalidKey);
        });
    }
}