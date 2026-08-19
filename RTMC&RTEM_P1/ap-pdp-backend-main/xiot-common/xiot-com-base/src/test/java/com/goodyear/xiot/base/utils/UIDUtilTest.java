package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UIDUtilTest {

    @Test
    void testGetUUid() {
        long uid1 = UIDUtil.getUUid();
        long uid2 = UIDUtil.getUUid();
        
        assertTrue(uid1 > 0);
        assertTrue(uid2 > 0);
        assertTrue(uid2 >= uid1); // 后生成的UID应该大于等于先前生成的
    }

    @Test
    void testGetUUidMultipleTimes() throws InterruptedException {
        long[] uids = new long[10];
        for (int i = 0; i < 10; i++) {
            uids[i] = UIDUtil.getUUid();
            Thread.sleep(1); // 确保时间戳不同
        }
        
        // 检查UID是递增的
        for (int i = 0; i < 9; i++) {
            assertTrue(uids[i] <= uids[i + 1]);
        }
    }

    @Test
    void testUidFormat() {
        long uid = UIDUtil.getUUid();
        String uidStr = String.valueOf(uid);
        
        // UID应该是一个表示时间的数字格式
        assertTrue(uidStr.length() >= 14); // 至少包含年月日时分秒和序号
    }
}