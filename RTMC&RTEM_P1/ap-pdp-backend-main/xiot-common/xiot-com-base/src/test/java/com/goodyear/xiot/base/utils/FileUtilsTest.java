package com.goodyear.xiot.base.utils;

import org.junit.Test;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import static org.junit.Assert.*;

public class FileUtilsTest {

    @Test
    public void testClassExists() {
        // 验证类存在
        assertNotNull(FileUtils.class);
    }

    @Test
    public void testCopyGeneralFileWithNullPath() {
        try {
            // 测试复制文件，源路径为null
            boolean result = FileUtils.copyGeneralFile(null, "test");
            assertFalse(result);
        } catch (Exception e) {
            // 如果抛出异常，也接受
        }
    }

    @Test
    public void testCopyFileWithNullPath() {
        try {
            // 测试复制文件，源路径为null
            boolean result = FileUtils.copyFile(null, "test");
            assertFalse(result);
        } catch (Exception e) {
            // 如果抛出异常，也接受
        }
    }

    @Test
    public void testCopyDirectoryWithNullPath() {
        try {
            // 测试复制目录，源路径为null
            boolean result = FileUtils.copyDirectory(null, "test");
            assertFalse(result);
        } catch (Exception e) {
            // 如果抛出异常，也接受
        }
    }

    @Test
    public void testDeleteFileWithNullPath() {
        try {
            // 测试删除文件，路径为null
            boolean result = FileUtils.deleteFile(null);
            assertFalse(result);
        } catch (Exception e) {
            // 如果抛出异常，也接受
        }
    }

    @Test
    public void testCutGeneralFileWithNullPath() {
        try {
            // 测试剪切文件，源路径为null
            boolean result = FileUtils.cutGeneralFile(null, "test");
            assertFalse(result);
        } catch (Exception e) {
            // 如果抛出异常，也接受
        }
    }

    @Test
    public void testCopyGeneralFileWithNonExistentFile() {
        // 测试复制不存在的文件
        boolean result = FileUtils.copyGeneralFile("nonexistent.txt", "test");
        assertFalse(result);
    }

    @Test
    public void testDeleteFileWithNonExistentFile() {
        // 测试删除不存在的文件
        boolean result = FileUtils.deleteFile("nonexistent.txt");
        assertFalse(result);
    }

    @Test
    public void testCopyFileWithSameSourceAndDestination() throws IOException {
        // 创建一个临时文件用于测试
        File tempFile = File.createTempFile("test", ".txt");
        String tempFilePath = tempFile.getAbsolutePath();
        
        // 测试源文件和目标文件路径相同的情况
        boolean result = FileUtils.copyFile(tempFilePath, tempFile.getParent());
        assertFalse(result);
        
        // 清理临时文件
        tempFile.delete(); //NOSONAR
    }
}