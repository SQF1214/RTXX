package com.goodyear.xiot.base.utils;

/**
 * User: fredric
 * Date: 2020/3/16
 * Time: 9:10 上午
 * Description:
 */
public class CrcUtils {
    private final static int[] CRC_TABLE = new int[]{
            0x0000, 0x1021, 0x2042, 0x3063, 0x4084, 0x50a5, 0x60c6, 0x70e7,
            0x8108, 0x9129, 0xa14a, 0xb16b, 0xc18c, 0xd1ad, 0xe1ce, 0xf1ef
    };

    public static int calcCRC16(int[] data){
        return doCalcCRC16(data, 0, data.length);
    }

    public static int doCalcCRC16(int[] data, int offset, int length){
        long i;
        int idx = offset;
        int crc = 0;

        while ((length--) > 0) {
            i = (crc >> 12) ^ ((long) data[idx] >> 4);
            crc = CRC_TABLE[(int) (i & 0x0FL)] ^ (crc << 4);
            crc &= 0xFFFF;
            i = (crc >> 12) ^ ((long) data[idx] >> 0); // NOSONAR
            crc = CRC_TABLE[(int) (i & 0x0FL)] ^ (crc << 4);
            crc &= 0xFFFF;
            idx++;
        }

        return (crc & 0xFFFF);
    }

    public static int doCalcCRC16(byte[] data, int offset, int length){
        long i;
        int idx = offset;
        int crc = 0;

        while ((length--) > 0) {
            i = (crc >> 12) ^ ((long) data[idx] >> 4);
            crc = CRC_TABLE[(int) (i & 0x0FL)] ^ (crc << 4);
            crc &= 0xFFFF;
            i = (crc >> 12) ^ ((long) data[idx] >> 0); // NOSONAR
            crc = CRC_TABLE[(int) (i & 0x0FL)] ^ (crc << 4);
            crc &= 0xFFFF;
            idx++;
        }

        return (crc & 0xFFFF);
    }

    public static byte getMSB(int crc){
        return (byte) (crc >> 8 & 0xFF);
    }

    public static byte getLSB(int crc){
        return (byte) (crc & 0xFF);
    }

    public static void main(String[] args) {

        int[] content = {0x01, 0x21};

        int[] test = {0x01,0x61,0x01,0x01,0x01,0x01,0x01,
                0x01,0x01,0x01,0x01,0x01,0x01,0x01,0x01,0x01,0x01,0x01,
                0x01};//0x8d 0xff 0x25 0xdb

        int res = calcCRC16(test);

        System.out.printf("0x%02x",getMSB(res));
        System.out.printf("0x%02x",getLSB(res));


    }
}
