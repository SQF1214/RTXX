package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CrcUtilsTest {

    @Test
    void testCalcCRC16() {
        int[] data = {0x01, 0x21};
        int crc = CrcUtils.calcCRC16(data);
        // 验证CRC计算不抛出异常并且返回一个有效的值
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testDoCalcCRC16WithIntArray() {
        int[] data = {0x01, 0x61, 0x01, 0x01, 0x01, 0x01, 0x01,
                0x01, 0x01, 0x01, 0x01, 0x01, 0x01, 0x01, 0x01, 0x01, 0x01, 0x01,
                0x01};
        int crc = CrcUtils.doCalcCRC16(data, 0, data.length);
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testDoCalcCRC16WithByteArray() {
        byte[] data = {(byte) 0x01, (byte) 0x61, (byte) 0x01};
        int crc = CrcUtils.doCalcCRC16(data, 0, data.length);
        assertTrue(crc >= 0 && crc <= 0xFFFF);
    }

    @Test
    void testGetMSB() {
        int crc = 0x1234;
        byte msb = CrcUtils.getMSB(crc);
        assertEquals((byte) 0x12, msb);
    }

    @Test
    void testGetLSB() {
        int crc = 0x1234;
        byte lsb = CrcUtils.getLSB(crc);
        assertEquals((byte) 0x34, lsb);
    }

    @Test
    void testMSBAndLSBWithZero() {
        int crc = 0x0000;
        byte msb = CrcUtils.getMSB(crc);
        byte lsb = CrcUtils.getLSB(crc);
        assertEquals((byte) 0x00, msb);
        assertEquals((byte) 0x00, lsb);
    }

    @Test
    void testMSBAndLSBWithMaxValue() {
        int crc = 0xFFFF;
        byte msb = CrcUtils.getMSB(crc);
        byte lsb = CrcUtils.getLSB(crc);
        assertEquals((byte) 0xFF, msb);
        assertEquals((byte) 0xFF, lsb);
    }
}