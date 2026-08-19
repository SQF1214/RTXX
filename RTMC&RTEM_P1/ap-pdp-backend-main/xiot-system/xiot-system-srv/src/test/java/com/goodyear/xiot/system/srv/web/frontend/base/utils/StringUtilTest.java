package com.goodyear.xiot.system.srv.web.frontend.base.utils;

import org.junit.Test;
import static org.junit.Assert.*;

public class StringUtilTest {

    @Test
    public void testAppendPathCompent() {
        // 测试两个路径都有斜杠的情况
        String result1 = StringUtil.appendPathCompent("path1/", "/path2");
        assertEquals("path1/path2", result1);

        // 测试正常情况
        String result2 = StringUtil.appendPathCompent("path1", "path2");
        assertEquals("path1path2", result2);

        // 测试边界情况
        String result3 = StringUtil.appendPathCompent("", "");
        assertEquals("", result3);
    }

    @Test
    public void testGetDir() {
        // 测试正常路径
        String result1 = StringUtil.getDir("path1/path2/filename.txt");
        assertEquals("path1/path2/", result1);

        // 测试只有文件名
        String result2 = StringUtil.getDir("filename.txt");
        assertEquals("", result2);

        // 测试null情况
        String result3 = StringUtil.getDir(null);
        assertNull(result3);

        // 测试空字符串
        String result4 = StringUtil.getDir("");
        assertEquals("", result4);
    }

    @Test
    public void testGetFileName() {
        // 测试正常路径
        String result1 = StringUtil.getFileName("path1/path2/filename.txt");
        assertEquals("filename.txt", result1);

        // 测试只有文件名
        String result2 = StringUtil.getFileName("filename.txt");
        assertEquals("filename.txt", result2);

        // 测试空字符串
        String result3 = StringUtil.getFileName("");
        assertEquals("", result3);
    }
}