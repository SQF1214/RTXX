package com.goodyear.xiot.access.csv;

import com.goodyear.xiot.access.dto.*;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class UnifiedCsvParserIntegrationTest {

    @Test
    public void testParseAllCSVInDirectory() throws IOException {
        // 创建临时测试目录
        Path testDir = Files.createTempDirectory("csv_test");
        
        try {
            // 创建测试CSV文件
            createTestExt3File(testDir);
            createTestRtemFile(testDir);
            createTestElcmFile(testDir);
            
            // 执行测试
            Map<String, List<?>> results = UnifiedCsvParser.parseAllCSVInDirectory(testDir.toString());
            
            // 验证结果
            assertNotNull(results);
            assertFalse(results.isEmpty());
            assertTrue(results.containsKey("EXT3"));
            assertTrue(results.containsKey("RTEM"));
            assertTrue(results.containsKey("ELCM"));
            
            // 验证各类型数据
            List<?> ext3Data = results.get("EXT3");
            List<?> rtemData = results.get("RTEM");
            List<?> elcmData = results.get("ELCM");
            
            assertFalse(ext3Data.isEmpty());
            assertFalse(rtemData.isEmpty());
            assertFalse(elcmData.isEmpty());
            
            assertTrue(ext3Data.get(0) instanceof PHData);
            assertTrue(rtemData.get(0) instanceof RtemData);
            assertTrue(elcmData.get(0) instanceof ElcMsData);
            
        } finally {
            // 清理测试目录
            deleteDirectory(testDir);
        }
    }
    
    @Test
    public void testParseSingleCsvFile() throws IOException {
        // 创建临时测试目录
        Path testDir = Files.createTempDirectory("csv_single_test");
        
        try {
            // 创建测试CSV文件
            Path ext3File = createTestExt3File(testDir);
            
            // 执行测试
            Map<String, List<?>> results = UnifiedCsvParser.parseAllCSVInDirectory(ext3File.toString());
            
            // 验证结果
            assertNotNull(results);
            assertFalse(results.isEmpty());
            assertTrue(results.containsKey("EXT3"));
            assertFalse(results.get("EXT3").isEmpty());
            assertTrue(results.get("EXT3").get(0) instanceof PHData);
            
        } finally {
            // 清理测试目录
            deleteDirectory(testDir);
        }
    }
    
    @Test
    public void testParseEmptyDirectory() throws IOException {
        // 创建空的临时测试目录
        Path testDir = Files.createTempDirectory("csv_empty_test");
        
        try {
            // 执行测试
            Map<String, List<?>> results = UnifiedCsvParser.parseAllCSVInDirectory(testDir.toString());
            
            // 验证结果
            assertNotNull(results);
            assertTrue(results.isEmpty());
            
        } finally {
            // 清理测试目录
            deleteDirectory(testDir);
        }
    }
    
    @Test
    public void testParseInvalidDirectory() {
        // 测试不存在的目录
        try {
            UnifiedCsvParser.parseAllCSVInDirectory("./nonexistent_directory");
            fail("应该抛出IOException异常");
        } catch (IOException e) {
            // 预期的异常
        }
    }
    
    private Path createTestExt3File(Path dir) throws IOException {
        Path file = dir.resolve("equipment1_EXT3_data.csv");
        String content = "water_ph1_rt;water_ph2_rt;DateTime;e1_head_pres_rt;e2_head_pres_rt;e3_head_pres_rt;e4_head_pres_rt\n" +
                       "7.5;8.0;2023-01-01_10:00:00;100.0;101.0;102.0;103.0\n";
        Files.write(file, content.getBytes());
        return file;
    }
    
    private void createTestRtemFile(Path dir) throws IOException {
        Path file = dir.resolve("equipment2_MIX4_data.csv");
        String content = "EdgeTag;Data;TimestampUTC;unit\n" +
                       "Pul_TR402_AB_PM3000_kWh_E0;100;2023-01-01T10:00:00Z;kWh\n" +
                       "Pul_TR402_AB_PM3000_kWh_E3;101;2023-01-01T10:00:00Z;kWh\n" +
                       "Pul_TR402_AB_PM3000_kWh_E6;102;2023-01-01T10:00:00Z;kWh\n" +
                       "Pul_TR402_AB_PM3000_kWh_E9;103;2023-01-01T10:00:00Z;kWh\n";
        Files.write(file, content.getBytes());
    }
    
    private void createTestElcmFile(Path dir) throws IOException {
        Path file = dir.resolve("mixer-plc-1000ms-CNP04.csv");
        String content = "Batch_BatchNum,Batch_ChargeTime,Batch_DischargeTime,Mixer_Power,Recipe_CompoundName,Recipe_CompoundRev,mytyme\n" +
                       "123,100.5,200.5,50.5,Compound123,1,123456789\n";
        Files.write(file, content.getBytes());
    }
    
    private void deleteDirectory(Path dir) throws IOException {
        if (Files.exists(dir)) {
            Files.list(dir).forEach(path -> { //NOSONAR
                try {
                    if (Files.isDirectory(path)) {
                        deleteDirectory(path);
                    } else {
                        Files.delete(path);
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            Files.delete(dir);
        }
    }
}