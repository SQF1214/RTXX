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
//public class StringUtilAdditionalTest {
//
//    @Test
//    @DisplayName("测试分隔符常量")
//    public void testSeparatorConstant() {
//        assertEquals(String.valueOf((char)29), StringUtil.SEPERATOR);
//    }
//
//    @Test
//    @DisplayName("测试appendPathCompent边界情况")
//    public void testAppendPathCompentEdgeCases() {
//        // 测试null参数
//        assertEquals("/", StringUtil.appendPathCompent(null, "/"));
//        assertEquals("/", StringUtil.appendPathCompent("/", null));
//        assertEquals("", StringUtil.appendPathCompent(null, null));
//
//        // 测试空字符串
//        assertEquals("/", StringUtil.appendPathCompent("", "/"));
//        assertEquals("/", StringUtil.appendPathCompent("/", ""));
//
//        // 测试不以/结尾且不以/开头的情况
//        assertEquals("path1/path2", StringUtil.appendPathCompent("path1", "path2"));
//
//        // 测试都以/开头和结尾的情况
//        assertEquals("/path1/path2/", StringUtil.appendPathCompent("/path1/", "/path2/"));
//    }
//
//    @Test
//    @DisplayName("测试getDir边界情况")
//    public void testGetDirEdgeCases() {
//        // 测试根路径
//        assertEquals("/", StringUtil.getDir("/"));
//        assertEquals("/", StringUtil.getDir("/file.txt"));
//        assertEquals("/folder/", StringUtil.getDir("/folder/file.txt"));
//
//        // 测试只有文件名
//        assertEquals("", StringUtil.getDir("file.txt"));
//
//        // 测试以/结尾的路径
//        assertEquals("folder/subfolder/", StringUtil.getDir("folder/subfolder/"));
//        assertEquals("/folder/", StringUtil.getDir("/folder/"));
//
//        // 测试多层路径
//        assertEquals("folder1/folder2/folder3/", StringUtil.getDir("folder1/folder2/folder3/file.txt"));
//    }
//
//    @Test
//    @DisplayName("测试getFileName边界情况")
//    public void testGetFileNameEdgeCases() {
//        // 测试根路径
//        assertEquals("", StringUtil.getFileName("/"));
//
//        // 测试以/结尾的路径
//        assertEquals("folder", StringUtil.getFileName("folder/"));
//        assertEquals("file.txt", StringUtil.getFileName("folder/file.txt"));
//
//        // 测试多层路径
//        assertEquals("file.txt", StringUtil.getFileName("folder1/folder2/file.txt"));
//
//        // 测试只有文件名
//        assertEquals("file.txt", StringUtil.getFileName("file.txt"));
//    }
//
//    @Test
//    @DisplayName("测试castList边界情况")
//    public void testCastListEdgeCases() {
//        // 测试空列表
//        List<String> emptyList = new ArrayList<>();
//        List<String> result = StringUtil.castList(emptyList, String.class);
//        assertNotNull(result);
//        assertEquals(0, result.size());
//
//        // 测试包含不同类型元素的列表
//        List<Object> mixedList = new ArrayList<>();
//        mixedList.add("string");
//        mixedList.add(123);
//        mixedList.add(true);
//
//        // 这应该会抛出ClassCastException，因为不能将Integer和Boolean转换为String
//        assertThrows(ClassCastException.class, () -> {
//            StringUtil.castList(mixedList, String.class);
//        });
//    }
//}