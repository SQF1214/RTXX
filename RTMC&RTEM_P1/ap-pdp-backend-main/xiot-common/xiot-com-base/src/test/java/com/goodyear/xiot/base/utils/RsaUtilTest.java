package com.goodyear.xiot.base.utils;

import com.goodyear.xiot.base.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

public class RsaUtilTest {

    private static final String TEST_DATA = "This is a test message for RSA encryption and decryption";

    @Test
    @DisplayName("测试使用公钥加密和私钥解密")
    public void testEncryptByPublicKeyAndDecryptByPrivateKey() {
        // 执行公钥加密
        String encrypted = RsaUtil.encryptByPublicKey(TEST_DATA);
        assertNotNull(encrypted);
        assertNotEquals(TEST_DATA, encrypted);

        // 执行私钥解密
        String decrypted = RsaUtil.decryptByPrivateKey(encrypted);
        assertEquals(TEST_DATA, decrypted);
    }

    @Test
    @DisplayName("测试使用私钥加密和公钥解密")
    public void testEncryptByPrivateKeyAndDecryptByPublicKey() {
        // 执行私钥加密
        String encrypted = RsaUtil.encryptByPrivateKey(TEST_DATA);
        assertNotNull(encrypted);
        assertNotEquals(TEST_DATA, encrypted);

        // 执行公钥解密
        String decrypted = RsaUtil.decryptByPublicKey(encrypted);
        assertEquals(TEST_DATA, decrypted);
    }

    @Test
    @DisplayName("测试RSA加密解密中文内容")
    public void testRSAEncryptAndDecryptChinese() {
        String chineseData = "This is a test message in Chinese for RSA encryption and decryption";

        // 使用公钥加密
        String encrypted = RsaUtil.encryptByPublicKey(chineseData);
        assertNotNull(encrypted);
        assertNotEquals(chineseData, encrypted);

        // 使用私钥解密
        String decrypted = RsaUtil.decryptByPrivateKey(encrypted);
        assertEquals(chineseData, decrypted);
    }

    @Test
    @DisplayName("测试空字符串RSA加密解密")
    public void testRSAEncryptAndDecryptEmptyString() {
        String emptyData = "";

        // 使用公钥加密
        String encrypted = RsaUtil.encryptByPublicKey(emptyData);
        assertNotNull(encrypted);

        // 使用私钥解密
        String decrypted = RsaUtil.decryptByPrivateKey(encrypted);
        assertEquals(emptyData, decrypted);
    }

    @Test
    @DisplayName("测试特殊字符RSA加密解密")
    public void testRSAEncryptAndDecryptSpecialChars() {
        String specialData = "!@#$%^&*()_+-=[]{}|;':\",./<>?";

        // 使用公钥加密
        String encrypted = RsaUtil.encryptByPublicKey(specialData);
        assertNotNull(encrypted);
        assertNotEquals(specialData, encrypted);

        // 使用私钥解密
        String decrypted = RsaUtil.decryptByPrivateKey(encrypted);
        assertEquals(specialData, decrypted);
    }

    @Test
    @DisplayName("测试使用错误的密钥解密")
    public void testDecryptWithInvalidData() {
        String invalidData = "invalid_encrypted_data";

        // 使用公钥解密无效数据应该抛出异常
        assertThrows(BusinessException.class, () -> {
            RsaUtil.decryptByPublicKey(invalidData);
        });
    }

    @Test
    @DisplayName("测试长字符串RSA加密解密")
    public void testRSAEncryptAndDecryptLongString() {
        StringBuilder longDataBuilder = new StringBuilder();
        for (int i = 0; i < 200; i++) {
            longDataBuilder.append("This is a long test message. ");
        }
        String longData = longDataBuilder.toString();

        // 使用公钥加密
        String encrypted = RsaUtil.encryptByPublicKey(longData);
        assertNotNull(encrypted);
        assertNotEquals(longData, encrypted);

        // 使用私钥解密
        String decrypted = RsaUtil.decryptByPrivateKey(encrypted);
        assertEquals(longData, decrypted);
    }
}