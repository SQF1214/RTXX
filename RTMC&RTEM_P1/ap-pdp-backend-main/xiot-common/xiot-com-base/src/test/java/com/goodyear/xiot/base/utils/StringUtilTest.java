//package com.goodyear.xiot.base.utils;
//
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.DisplayName;
//
//import java.util.ArrayList;
//import java.util.List;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//public class StringUtilTest {
//
//    @Test
//    @DisplayName("测试首字母大写")
//    public void testFirstToUpper() {
//        assertEquals("Hello", StringUtil.firstToUpper("hello"));
//        assertEquals("World", StringUtil.firstToUpper("world"));
//        assertEquals("A", StringUtil.firstToUpper("a"));
//        assertEquals("", StringUtil.firstToUpper(""));
//        assertNull(StringUtil.firstToUpper(null));
//    }
//
//    @Test
//    @DisplayName("测试首字母小写")
//    public void testFirstToLower() {
//        assertEquals("hello", StringUtil.firstToLower("Hello"));
//        assertEquals("world", StringUtil.firstToLower("World"));
//        assertEquals("a", StringUtil.firstToLower("A"));
//        assertEquals("", StringUtil.firstToLower(""));
//        assertNull(StringUtil.firstToLower(null));
//    }
//
//    @Test
//    @DisplayName("测试隐藏身份证号后四位")
//    public void testHideIdcardLastFourNum() {
//        // 正常情况
//        assertEquals("123456****", StringUtil.hideIdcardLastFourNum("1234567890"));
//        assertEquals("123****", StringUtil.hideIdcardLastFourNum("1234567"));
//
//        // 边界情况
//        assertNull(StringUtil.hideIdcardLastFourNum(null));
//        assertEquals("", StringUtil.hideIdcardLastFourNum(""));
//        assertEquals("123", StringUtil.hideIdcardLastFourNum("123"));
//        assertEquals("12****", StringUtil.hideIdcardLastFourNum("123456"));
//    }
//
//    @Test
//    @DisplayName("测试隐藏电话号码中间四位")
//    public void testHideTelephoneFourNum() {
//        // 正常情况
//        assertEquals("138****5678", StringUtil.hideTelephoneFourNum("13812345678"));
//        assertEquals("159****9876", StringUtil.hideTelephoneFourNum("15987659876"));
//
//        // 边界情况
//        assertNull(StringUtil.hideTelephoneFourNum(null));
//        assertEquals("", StringUtil.hideTelephoneFourNum(""));
//        assertEquals("123", StringUtil.hideTelephoneFourNum("123"));
//        assertEquals("123456789012", StringUtil.hideTelephoneFourNum("123456789012")); // 长度不是11位
//        assertEquals("123", StringUtil.hideTelephoneFourNum("123")); // 长度不足11位
//    }
//
//    @Test
//    @DisplayName("测试判断字符串是否为空")
//    public void testIsEmpty() {
//        assertTrue(StringUtil.isEmpty(null));
//        assertTrue(StringUtil.isEmpty(""));
//        assertTrue(StringUtil.isEmpty(" "));
//        assertTrue(StringUtil.isEmpty("   "));
//        assertFalse(StringUtil.isEmpty("a"));
//        assertFalse(StringUtil.isEmpty("hello"));
//    }
//
//    @Test
//    @DisplayName("测试路径拼接")
//    public void testAppendPathCompent() {
//        assertEquals("path1/path2", StringUtil.appendPathCompent("path1", "path2"));
//        assertEquals("path1/path2", StringUtil.appendPathCompent("path1/", "/path2"));
//        assertEquals("path1/path2/", StringUtil.appendPathCompent("path1", "path2/"));
//        assertEquals("path1/path2/", StringUtil.appendPathCompent("path1/", "/path2/"));
//    }
//
//    @Test
//    @DisplayName("测试获取目录路径")
//    public void testGetDir() {
//        assertEquals("folder1/folder2/", StringUtil.getDir("folder1/folder2/file.txt"));
//        assertEquals("", StringUtil.getDir("file.txt"));
//        assertEquals("folder1/folder2/", StringUtil.getDir("folder1/folder2/folder3"));
//        assertNull(StringUtil.getDir(null));
//        assertEquals("", StringUtil.getDir(""));
//    }
//
//    @Test
//    @DisplayName("测试获取文件名")
//    public void testGetFileName() {
//        assertEquals("file.txt", StringUtil.getFileName("folder1/folder2/file.txt"));
//        assertEquals("file.txt", StringUtil.getFileName("file.txt"));
//        assertEquals("folder3", StringUtil.getFileName("folder1/folder2/folder3"));
//        assertEquals("file.txt", StringUtil.getFileName("folder1/folder2/file.txt"));
//        assertEquals("", StringUtil.getFileName(""));
//        assertNull(StringUtil.getFileName(null));
//    }
//
//    @Test
//    @DisplayName("测试类型转换")
//    public void testCastList() {
//        // 准备测试数据
//        List<String> stringList = new ArrayList<>();
//        stringList.add("item1");
//        stringList.add("item2");
//
//        // 执行测试
//        List<String> result = StringUtil.castList(stringList, String.class);
//
//        // 验证结果
//        assertNotNull(result);
//        assertEquals(2, result.size());
//        assertEquals("item1", result.get(0));
//        assertEquals("item2", result.get(1));
//
//        // 测试null情况
//        assertNull(StringUtil.castList(null, String.class));
//
//        // 测试非List对象
//        assertNull(StringUtil.castList("not a list", String.class));
//    }
//}