package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CrcUtilsAdditionalTest {

    @Test
    void testCalcCRC16WithEmptyArray() {
        int[] data = {};
        int crc = CrcUtils.calcCRC16(data);
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testCalcCRC16WithSingleElement() {
        int[] data = {0xFF};
        int crc = CrcUtils.calcCRC16(data);
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testCalcCRC16WithZeroElements() {
        int[] data = {0x00, 0x00, 0x00};
        int crc = CrcUtils.calcCRC16(data);
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testDoCalcCRC16WithIntArrayAndOffset() {
        int[] data = {0x01, 0x02, 0x03, 0x04, 0x05};
        int crc = CrcUtils.doCalcCRC16(data, 1, 3); // 从索引1开始，长度为3
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testDoCalcCRC16WithByteArrayAndOffset() {
        byte[] data = {(byte) 0x01, (byte) 0x02, (byte) 0x03, (byte) 0x04, (byte) 0x05};
        int crc = CrcUtils.doCalcCRC16(data, 1, 3); // 从索引1开始，长度为3
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testDoCalcCRC16WithFullRange() {
        int[] data = new int[256];
        for (int i = 0; i < 256; i++) {
            data[i] = i;
        }
        int crc = CrcUtils.doCalcCRC16(data, 0, data.length);
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testDoCalcCRC16WithByteArrayFullRange() {
        byte[] data = new byte[256];
        for (int i = 0; i < 256; i++) {
            data[i] = (byte) i;
        }
        int crc = CrcUtils.doCalcCRC16(data, 0, data.length);
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testGetMSBWithVariousValues() {
        assertEquals((byte) 0xAB, CrcUtils.getMSB(0xABCD));
        assertEquals((byte) 0x00, CrcUtils.getMSB(0x00FF));
        assertEquals((byte) 0xFF, CrcUtils.getMSB(0xFFFF));
    }

    @Test
    void testGetLSBWithVariousValues() {
        assertEquals((byte) 0xCD, CrcUtils.getLSB(0xABCD));
        assertEquals((byte) 0xFF, CrcUtils.getLSB(0x00FF));
        assertEquals((byte) 0xFF, CrcUtils.getLSB(0xFFFF));
    }

    @Test
    void testCRC16CalculationConsistency() {
        // 测试int[]和byte[]版本的一致性
        int[] intData = {0x41, 0x42, 0x43}; // "ABC"的ASCII码
        byte[] byteData = {0x41, 0x42, 0x43}; // "ABC"的ASCII码

        int crcFromInt = CrcUtils.doCalcCRC16(intData, 0, intData.length);
        int crcFromByte = CrcUtils.doCalcCRC16(byteData, 0, byteData.length);

        assertEquals(crcFromInt, crcFromByte);
    }

    @Test
    void testCRC16WithNegativeBytes() {
        // 测试包含负数的byte数组（Java中byte是有符号的）
        byte[] data = {(byte) 0xFF, (byte) 0xFE, (byte) 0xFD};
        int crc = CrcUtils.doCalcCRC16(data, 0, data.length);
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }
}