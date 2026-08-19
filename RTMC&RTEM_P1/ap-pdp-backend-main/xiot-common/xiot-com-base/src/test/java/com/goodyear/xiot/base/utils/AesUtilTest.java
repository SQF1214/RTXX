package com.goodyear.xiot.base.utils;

import org.junit.Test;
import static org.junit.Assert.*;

public class AesUtilTest {

    private static final byte[] TEST_KEY = "p1iOAqBWl8AmMKg2".getBytes();
    private static final byte[] TEST_DATA = "Hello, World!".getBytes();
    private static final byte[] EMPTY_DATA = new byte[0];

    @Test
    public void testEncode() {
        // 执行加密
        byte[] encrypted = AesUtil.encode(TEST_KEY, TEST_DATA);

        // 验证结果不为空
        assertNotNull(encrypted);
        // 验证加密后的数据与原始数据不同
        assertNotEquals(TEST_DATA, encrypted);
    }

    @Test
    public void testDecode() {
        // 先加密数据
        byte[] encrypted = AesUtil.encode(TEST_KEY, TEST_DATA);

        // 执行解密
        byte[] decrypted = AesUtil.decode(TEST_KEY, encrypted);

        // 验证解密后的数据与原始数据相同
        assertArrayEquals(TEST_DATA, decrypted);
    }

    @Test
    public void testEncodeAndDecodeWithEmptyData() {
        // 加密空数据
        byte[] encrypted = AesUtil.encode(TEST_KEY, EMPTY_DATA);

        // 验证结果不为空
        assertNotNull(encrypted);

        // 解密
        byte[] decrypted = AesUtil.decode(TEST_KEY, encrypted);

        // 验证解密后的数据与原始数据相同
        assertArrayEquals(EMPTY_DATA, decrypted);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEncodeWithNullKey() {
        // 使用null密钥加密数据
        AesUtil.encode(null, TEST_DATA);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDecodeWithNullKey() {
        // 使用null密钥解密数据
        AesUtil.decode(null, TEST_DATA);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEncodeWithNullData() {
        // 使用null数据加密
        AesUtil.encode(TEST_KEY, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDecodeWithNullData() {
        // 使用null数据解密
        AesUtil.decode(TEST_KEY, null);
    }
}