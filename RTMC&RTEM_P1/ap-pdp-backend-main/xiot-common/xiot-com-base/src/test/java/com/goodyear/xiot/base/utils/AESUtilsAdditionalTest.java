package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

public class AESUtilsAdditionalTest {

    private static final String VALID_KEY = "qwertyuiopasdfgh";
    private static final String INVALID_KEY = "short";

    @Test
    @DisplayName("测试使用16位密钥加密解密长文本")
    public void testAESEncryptAndDecryptLongText() throws Exception {
        String longText = "这是一段很长的测试文本，用于测试AES加密和解密功能。" +
                "我们需要确保长文本能够被正确加密和解密。" +
                "文本中包含中文字符，这可以测试编码处理是否正确。" +
                "此外，我们还需要确保加密后的文本可以被正确解密回原始文本。" +
                "如果解密后的文本与原始文本一致，则说明加密解密功能正常工作。";
        
        // 执行加密
        String encrypted = AESUtils.AESencrypt(longText, VALID_KEY);
        assertNotNull(encrypted);
        assertNotEquals(longText, encrypted);
        
        // 执行解密
        String decrypted = AESUtils.AESdecrypt(encrypted, VALID_KEY);
        assertEquals(longText, decrypted);
    }

    @Test
        @DisplayName("测试使用特殊字符密钥")
    public void testAESEncryptAndDecryptWithSpecialKey() throws Exception {
        String data = "Test data";
        String specialKey = "!@#$%^&*()_+-=[]";
        
        // 执行加密
        String encrypted = AESUtils.AESencrypt(data, specialKey);
        assertNotNull(encrypted);
        assertNotEquals(data, encrypted);
        
        // 执行解密
        String decrypted = AESUtils.AESdecrypt(encrypted, specialKey);
        assertEquals(data, decrypted);
    }

    @Test
    @DisplayName("测试使用数字密钥")
    public void testAESEncryptAndDecryptWithNumericKey() throws Exception {
        String data = "Test data";
        String numericKey = "1234567890123456";
        
        // 执行加密
        String encrypted = AESUtils.AESencrypt(data, numericKey);
        assertNotNull(encrypted);
        assertNotEquals(data, encrypted);
        
        // 执行解密
        String decrypted = AESUtils.AESdecrypt(encrypted, numericKey);
        assertEquals(data, decrypted);
    }

    @Test
    @DisplayName("测试解密无效数据")
    public void testAESDecryptInvalidData() {
        String invalidData = "这不是有效的Base64编码数据!";
        
        // 应该抛出异常
        assertThrows(Exception.class, () -> {
            AESUtils.AESdecrypt(invalidData, VALID_KEY);
        });
    }

    @Test
    @DisplayName("测试空密钥")
    public void testAESEncryptWithEmptyKey() {
        String data = "Test data";
        String emptyKey = "";
        
        // 应该抛出异常
        assertThrows(Exception.class, () -> {
            AESUtils.AESencrypt(data, emptyKey);
        });
    }

    @Test
    @DisplayName("测试null数据加密")
    public void testAESEncryptNullData() {
        // 应该抛出异常
        assertThrows(Exception.class, () -> {
            AESUtils.AESencrypt(null, VALID_KEY);
        });
    }

    @Test
    @DisplayName("测试null数据解密")
    public void testAESDecryptNullData() {
        // 应该抛出异常
        assertThrows(Exception.class, () -> {
            AESUtils.AESdecrypt(null, VALID_KEY);
        });
    }

    @Test
    @DisplayName("测试null密钥加密")
    public void testAESEncryptWithNullKey() {
        String data = "Test data";
        
        // 应该抛出异常
        assertThrows(Exception.class, () -> {
            AESUtils.AESencrypt(data, null);
        });
    }

    @Test
    @DisplayName("测试null密钥解密")
    public void testAESDecryptWithNullKey() {
        String data = "Test encrypted data";
        
        // 应该抛出异常
        assertThrows(Exception.class, () -> {
            AESUtils.AESdecrypt(data, null);
        });
    }
}