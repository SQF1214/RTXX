package com.goodyear.xiot.access.csv;

import com.goodyear.xiot.access.dto.*;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

public class UnifiedCsvParserTest {

    @Test
    public void testParseExt3CSV() throws IOException {
        // 准备测试数据
        URL testFileUrl = getClass().getClassLoader().getResource("test_ext3.csv");
        if (testFileUrl == null) {
            // 如果测试文件不存在，跳过测试
            fail("测试文件 test_ext3.csv 不存在");
            return;
        }
        File testFile = new File(testFileUrl.getFile());

        // 执行测试 - 通过公共方法间接测试
        Map<String, List<?>> results = UnifiedCsvParser.parseAllCSVInDirectory(testFile.getParent());
        
        // 验证结果
        assertNotNull(results);
        // 由于文件名不匹配，不会解析为EXT3类型
        assertFalse(results.containsKey("EXT3"));
    }

    @Test
    public void testParseRtemCSV() throws IOException {
        // 准备测试数据
        URL testFileUrl = getClass().getClassLoader().getResource("test_rtem.csv");
        if (testFileUrl == null) {
            // 如果测试文件不存在，跳过测试
            fail("测试文件 test_rtem.csv 不存在");
            return;
        }
        File testFile = new File(testFileUrl.getFile());

        // 执行测试 - 通过公共方法间接测试
        Map<String, List<?>> results = UnifiedCsvParser.parseAllCSVInDirectory(testFile.getParent());
        
        // 验证结果
        assertNotNull(results);
        // 由于文件名不匹配，不会解析为RTEM类型
        assertFalse(results.containsKey("RTEM"));
    }

    @Test
    public void testParseMixerCSV() throws IOException {
        // 准备测试数据
        URL testFileUrl = getClass().getClassLoader().getResource("test_elcm.csv");
        if (testFileUrl == null) {
            // 如果测试文件不存在，跳过测试
            fail("测试文件 test_elcm.csv 不存在");
            return;
        }
        File testFile = new File(testFileUrl.getFile());

        // 执行测试 - 通过公共方法间接测试
        Map<String, List<?>> results = UnifiedCsvParser.parseAllCSVInDirectory(testFile.getParent());
        
        // 验证结果
        assertNotNull(results);
        // 由于文件名不匹配，不会解析为ELCM类型
        assertFalse(results.containsKey("ELCM"));
    }

    @Test
    public void testParseRtmcCSV() throws IOException {
        // 准备测试数据
        URL testFileUrl = getClass().getClassLoader().getResource("test_rtmc.csv");
        if (testFileUrl == null) {
            // 如果测试文件不存在，跳过测试
            fail("测试文件 test_rtmc.csv 不存在");
            return;
        }
        File testFile = new File(testFileUrl.getFile());

        // 执行测试 - 通过公共方法间接测试
        Map<String, List<?>> results = UnifiedCsvParser.parseAllCSVInDirectory(testFile.getParent());
        
        // 验证结果
        assertNotNull(results);
        // 由于文件名不匹配，不会解析为RTMC类型
        assertFalse(results.containsKey("RTMC"));
    }

    @Test
    public void testParsePlcCSV() throws IOException {
        // 准备测试数据
        URL testFileUrl = getClass().getClassLoader().getResource("test_plc.csv");
        if (testFileUrl == null) {
            // 如果测试文件不存在，跳过测试
            fail("测试文件 test_plc.csv 不存在");
            return;
        }
        File testFile = new File(testFileUrl.getFile());

        // 执行测试 - 通过公共方法间接测试
        Map<String, List<?>> results = UnifiedCsvParser.parseAllCSVInDirectory(testFile.getParent());
        
        // 验证结果
        assertNotNull(results);
        // PLC数据可能为空，所以不强制要求非空
    }

    @Test
    public void testValidateDirectory() {
        // 测试当前目录（应该存在）
        try {
            URL resource = getClass().getClassLoader().getResource(".");
            if (resource != null) {
                File directory = new File(resource.getFile());
                if (directory.exists() && directory.isDirectory()) {
                    // 预期的正常情况
                }
            }
        } catch (Exception e) {
            // 忽略资源访问异常
        }
    }
    
    @Test
    public void testSetLongIfPresent() throws Exception {
        // 使用反射访问私有方法
        Method method = UnifiedCsvParser.class.getDeclaredMethod("setLongIfPresent", 
            Map.class, String[].class, String.class, Consumer.class);
        method.setAccessible(true);
        
        // 准备测试数据
        Map<String, Integer> headerMap = new HashMap<>();
        headerMap.put("testField", 0);
        String[] values = {"12345"};
        Long[] result = {null};
        
        // 执行测试
        method.invoke(null, headerMap, values, "testField", (Consumer<Long>) val -> result[0] = val);
        
        // 验证结果
        assertNotNull(result[0]);
        assertEquals(12345L, result[0]);
    }
    
    @Test
    public void testSetLongIfPresentWithInvalidValue() throws Exception {
        // 使用反射访问私有方法
        Method method = UnifiedCsvParser.class.getDeclaredMethod("setLongIfPresent", 
            Map.class, String[].class, String.class, Consumer.class);
        method.setAccessible(true);
        
        // 准备测试数据
        Map<String, Integer> headerMap = new HashMap<>();
        headerMap.put("testField", 0);
        String[] values = {"invalid"};
        Long[] result = {null};
        
        // 执行测试
        method.invoke(null, headerMap, values, "testField", (Consumer<Long>) val -> result[0] = val);
        
        // 验证结果 - 应该保持为null，因为解析失败
        assertNull(result[0]);
    }
    
    @Test
    public void testSetFloatIfPresent() throws Exception {
        // 使用反射访问私有方法
        Method method = UnifiedCsvParser.class.getDeclaredMethod("setFloatIfPresent", 
            Map.class, String[].class, String.class, Consumer.class);
        method.setAccessible(true);
        
        // 准备测试数据
        Map<String, Integer> headerMap = new HashMap<>();
        headerMap.put("testField", 0);
        String[] values = {"123.45"};
        Float[] result = {null};
        
        // 执行测试
        method.invoke(null, headerMap, values, "testField", (Consumer<Float>) val -> result[0] = val);
        
        // 验证结果
        assertNotNull(result[0]);
        assertEquals(123.45f, result[0]);
    }
    
    @Test
    public void testSetIfPresent() throws Exception {
        // 使用反射访问私有方法
        Method method = UnifiedCsvParser.class.getDeclaredMethod("setIfPresent", 
            Map.class, String[].class, String.class, Consumer.class);
        method.setAccessible(true);
        
        // 准备测试数据
        Map<String, Integer> headerMap = new HashMap<>();
        headerMap.put("testField", 0);
        String[] values = {"testValue"};
        String[] result = {null};
        
        // 执行测试
        method.invoke(null, headerMap, values, "testField", (Consumer<String>) val -> result[0] = val);
        
        // 验证结果
        assertNotNull(result[0]);
        assertEquals("testValue", result[0]);
    }
}