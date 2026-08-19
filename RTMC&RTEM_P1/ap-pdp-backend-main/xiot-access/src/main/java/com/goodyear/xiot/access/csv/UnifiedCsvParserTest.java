//package com.goodyear.xiot.access.csv;
//
//import com.goodyear.xiot.access.dto.ElcMsData;
//import com.goodyear.xiot.access.dto.PHData;
//import com.goodyear.xiot.access.dto.RtemData;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.commons.csv.CSVFormat;
//import org.apache.commons.csv.CSVParser;
//import org.apache.commons.csv.CSVRecord;
//
//import java.io.*;
//import java.nio.charset.StandardCharsets;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//import java.util.*;
//import java.util.function.Consumer;
//import java.util.stream.Collectors;
//import java.util.stream.Stream;
//
//@Slf4j
//public class UnifiedCsvParserTest {
//    public static Path validateDirectory(String directoryPath) throws IOException {
//        // 路径标准化处理
//        Path dirPath = Paths.get(directoryPath)
//                .normalize()
//                .toAbsolutePath();
//
//        // 检查是否存在
//        if (!Files.exists(dirPath)) {
//            throw new IOException(String.format(
//                    "目录不存在 [路径: %s, 工作目录: %s]",
//                    dirPath,
//                    Paths.get("").toAbsolutePath()
//            ));
//        }
//
//        // 检查是否是目录
//        if (!Files.isDirectory(dirPath)) {
//            throw new IOException("路径不是目录: " + dirPath);
//        }
//
//        // 检查可读性
//        if (!Files.isReadable(dirPath)) {
//            throw new IOException(String.format(
//                    "目录不可读 [路径: %s, 权限: %s]",
//                    dirPath,
//                    Files.getPosixFilePermissions(dirPath)
//            ));
//        }
//
//        // 解析符号链接（可选）
//        try {
//            return dirPath.toRealPath();
//        } catch (IOException e) {
//            throw new IOException("解析真实路径失败: " + dirPath, e);
//        }
//    }
//    // 主解析方法 - 处理目录下所有CSV文件
//    public static Map<String, List<?>> parseAllCSVInDirectory(String directoryPath) throws IOException {
//        Map<String, List<?>> results = new HashMap<>();
//        List<PHData> ext3Data = new ArrayList<>();
//        List<RtemData> rtemData = new ArrayList<>();
//        List<ElcMsData> elcMsData = new ArrayList<>();
//      //  log.info("开始解析目录: {}", directoryPath);
//
//        try {
//            Path dirPath = validateDirectory(directoryPath); // 使用之前改进的validateDirectory
//            // 如果是文件，直接处理
//            if (Files.isRegularFile(dirPath)) {
//                String fileName = dirPath.getFileName().toString();
//                if (fileName.toLowerCase().endsWith(".csv")) {
//                    return parseSingleCsvFile(dirPath);
//                } else {
//                    throw new IOException("文件不是CSV格式: " + dirPath);
//                }
//            }else {
//                // 使用try-with-resources确保流关闭
//                List<Path> csvFiles;
//                try (Stream<Path> stream = Files.list(dirPath)) {
//                    csvFiles = stream
//                            .filter(path -> {
//                                String filename = path.getFileName().toString();
//                                return filename.toLowerCase().endsWith(".csv")
//                                        && Files.isRegularFile(path);
//                            })
//                            .collect(Collectors.toList());
//                }
//
//           //     log.info("找到CSV文件: " + csvFiles);
//                if (csvFiles.isEmpty()) {
//                    log.info("目录中没有CSV文件: " + dirPath.toAbsolutePath());
//                    return results;
//                }
//                for (Path csvFile : csvFiles) {
//                    try {
//                        String fileName = csvFile.getFileName().toString();
//                        String equipment = fileName.split("_")[1]; // 提取设备名
//
//                        if (fileName.toLowerCase().contains("ext3")) {
//                            ext3Data.addAll(parseExt3CSV(csvFile, equipment));
//                        } else if (fileName.toLowerCase().contains("mix4")) {
//                            rtemData.addAll(parseRtemCSV(csvFile, equipment));
//                        }else if (fileName.contains("mixer-plc-1000ms-CNP04")) {
//                            elcMsData.addAll(parseMixerCSV(csvFile, equipment));
//                        }
//                        else {
//                            log.info("无法识别的文件类型: " + fileName);
//                        }
//                    } catch (IOException e) {
//                        log.info("解析文件出错: " + csvFile.getFileName() + " - " + e.getMessage());
//                    }
//                }
//                // 继续处理文件...
//            }
//        } catch (IOException e) {
//            throw new RuntimeException("处理目录失败: " + directoryPath, e);
//        }
//        results.put("EXT3", ext3Data);
//        results.put("RTEM", rtemData);
//        results.put("ELCM", elcMsData);
//        return results;
//    }
//
//    private static Map<String, List<?>> parseSingleCsvFile(Path csvFile) throws IOException {
//        Map<String, List<?>> results = new HashMap<>();
//        String fileName = csvFile.getFileName().toString();
//        String equipment = fileName.split("_")[1]; // 提取设备名
//
//        if (fileName.toLowerCase().contains("ext3")) {
//            results.put("EXT3", parseExt3CSV(csvFile, equipment));
//        } else if (fileName.toLowerCase().contains("mix4")) {
//            results.put("RTEM", parseRtemCSV(csvFile, equipment));
//        }
//        else if (fileName.toLowerCase().contains("mixer-plc-1000ms-CNP04")) {
//            results.put("ELCM", parseMixerCSV(csvFile, equipment));
//        }
//        else {
//            log.warn("无法识别的文件类型: {}", fileName);
//        }
//        return results;
//    }
//
//    // EXT3文件解析逻辑
//    private static List<PHData> parseExt3CSV(Path csvFile, String equipment) throws IOException {
//        List<PHData> phDataList = new ArrayList<>();
//
//        try (BufferedReader br = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
//            String headerLine = br.readLine();
//            if (headerLine == null) {
//                throw new IOException("文件为空: " + csvFile.getFileName());
//            }
//         //   log.info("处理parseExt3CSV");
//            String[] headers = headerLine.split(";");
//            Map<String, Integer> headerMap = new HashMap<>();
//            for (int i = 0; i < headers.length; i++) {
//                headerMap.put(headers[i], i);
//            }
//
//            String line;
//            while ((line = br.readLine()) != null) {
//                try {
//                    String[] values = line.split(";");
//                    PHData phData = new PHData();
//                    phData.setEquipment(equipment);
//
//                    if (headerMap.containsKey("water_ph1")) {
//                        phData.setWater_ph1(parseDoubleSafely(values[headerMap.get("water_ph1")]));
//                    }
//                    if (headerMap.containsKey("water_ph2")) {
//                        phData.setWater_ph2(parseDoubleSafely(values[headerMap.get("water_ph2")]));
//                    }
//                    if (headerMap.containsKey("DateTime")) {
//                        phData.setDateTime(values[headerMap.get("DateTime")].replace("_", "").trim());
//                    }
//                    if (headerMap.containsKey("e1_head_pres")) {
//                        phData.setE1HeadPres(parseDoubleSafely(values[headerMap.get("e1_head_pres")]));
//                    }
//                    if (headerMap.containsKey("e2_head_pres")) {
//                        phData.setE2HeadPres(parseDoubleSafely(values[headerMap.get("e2_head_pres")]));
//                    }
//                    if (headerMap.containsKey("e3_head_pres")) {
//                        phData.setE3HeadPres(parseDoubleSafely(values[headerMap.get("e3_head_pres")]));
//                    }
//                    if (headerMap.containsKey("e4_head_pres")) {
//                        phData.setE4HeadPres(parseDoubleSafely(values[headerMap.get("e4_head_pres")]));
//                    }
//
//                    phDataList.add(phData);
//                } catch (Exception e) {
//                    System.err.println("解析行出错: " + line + "\n错误: " + e.getMessage());
//                }
//            }
//        }
//        return phDataList;
//    }
//    private static List<ElcMsData> parseMixerCSV(Path csvFile, String equipment) throws IOException {
//        List<ElcMsData> mixerDataList = new ArrayList<>();
//
//        try (BufferedReader br = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
//            String headerLine = br.readLine();
//            if (headerLine == null) {
//                throw new IOException("解析秒级 is empty: " + csvFile.getFileName());
//            }
//       //     log.info("解析秒级MixerCSV");
//
//            // Split headers by comma (CSV format)
//            String[] headers = headerLine.split(",");
//            Map<String, Integer> headerMap = new HashMap<>();
//            for (int i = 0; i < headers.length; i++) {
//                headerMap.put(headers[i], i);
//            }
//
//            String line;
//            while ((line = br.readLine()) != null) {
//                try {
//                    String[] values = line.split(",");
//                    ElcMsData mixerData = new ElcMsData();
//                    mixerData.setEquipment(equipment);
//
//                    if (headerMap.containsKey("Batch_BatchNum")) {
//                        mixerData.setBatchNum(parseIntSafely(values[headerMap.get("Batch_BatchNum")]));
//                    }
//                    if (headerMap.containsKey("Batch_ChargeTime")) {
//                        mixerData.setChargeTime(parseDoubleSafely(values[headerMap.get("Batch_ChargeTime")]));
//                    }
//                    if (headerMap.containsKey("Batch_DischargeTime")) {
//                        mixerData.setDischargeTime(parseDoubleSafely(values[headerMap.get("Batch_DischargeTime")]));
//                    }
//                    if (headerMap.containsKey("Mixer_Power")) {
//                        mixerData.setMixerPower(parseDoubleSafely(values[headerMap.get("Mixer_Power")]));
//                    }
//                    if (headerMap.containsKey("Recipe_CompoundName")) {
//                        mixerData.setCompoundName(values[headerMap.get("Recipe_CompoundName")].trim());
//                    }
//                    if (headerMap.containsKey("Recipe_CompoundRev")) {
//                        mixerData.setCompoundRev(parseIntSafely(values[headerMap.get("Recipe_CompoundRev")]));
//                    }
//                    if (headerMap.containsKey("mytyme")) {
//                        mixerData.setTimestamp(parseLongSafely(values[headerMap.get("mytyme")]));
//                    }
//
//                    mixerDataList.add(mixerData);
//                } catch (Exception e) {
//                    System.err.println("Error parsing line: " + line + "\nError: " + e.getMessage());
//                }
//            }
//        }
//        return mixerDataList;
//    }
//
//    private static Integer parseIntSafely(String value) {
//        try {
//            return value == null || value.isEmpty() ? null : Integer.parseInt(value);
//        } catch (NumberFormatException e) {
//            return null;
//        }
//    }
//
//    private static Long parseLongSafely(String value) {
//        try {
//            return value == null || value.isEmpty() ? null : Long.parseLong(value);
//        } catch (NumberFormatException e) {
//            return null;
//        }
//    }
//    private static List<RtemData> parseRtemCSV(Path csvFile, String equipment) throws IOException {
//        List<RtemData> rtemDataList = new ArrayList<>();
//      //  log.info("处理parseRtemCSV");
//        try (Reader reader = Files.newBufferedReader(csvFile);
//             CSVParser parser = new CSVParser(reader, CSVFormat.DEFAULT.withDelimiter(';').withFirstRecordAsHeader())) {
//
//            // 先收集所有相关数据到Map中，按EdgeTag分组
//            Map<String, Map<String, String>> edgeTagDataMap = new HashMap<>();
//
//            for (CSVRecord record : parser) {
//                String edgeTag = record.get("EdgeTag");
//                String dataValue = record.get("Data");
//                // 替换原来的Map.of()部分
//                Map<String, String> recordData = new HashMap<>();
//                recordData.put("Data", dataValue);
//                recordData.put("TimestampUTC", record.get("TimestampUTC"));
//                recordData.put("unit", record.get("unit"));
//                edgeTagDataMap.put(edgeTag, recordData);
//            }
//
//            // 创建RtemData对象并填充数据
//            RtemData data = new RtemData();
//            data.setEquipment(equipment);
//
//            // 设置时间戳（取第一条记录的时间戳）
//            if (!edgeTagDataMap.isEmpty()) {
//                String firstTimestamp = edgeTagDataMap.values().iterator().next().get("TimestampUTC");
//                data.setTimestampUTC(firstTimestamp);
//            }
//
//            // 设置所有可能存在的字段
//            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_kWh_E0", data::setPul_TR402_AB_PM3000_kWh_E0);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_kWh_E3", data::setPul_TR402_AB_PM3000_kWh_E3);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_kWh_E6", data::setPul_TR402_AB_PM3000_kWh_E6);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_kWh_E9", data::setPul_TR402_AB_PM3000_kWh_E9);
//
//            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V2", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V2);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V3", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V3);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I1", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I1);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I2", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I2);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I3", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I3);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_kWh", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_kWh);
//
//            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_V1", data::setPul_TR404_AB_PM1000_V1);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_V2", data::setPul_TR404_AB_PM1000_V2);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_V3", data::setPul_TR404_AB_PM1000_V3);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_I1", data::setPul_TR404_AB_PM1000_I1);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_I2", data::setPul_TR404_AB_PM1000_I2);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_I3", data::setPul_TR404_AB_PM1000_I3);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_kWh", data::setPul_TR404_AB_PM1000_kWh);
//
//            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_kWh", data::setPul_TR405_AB_PM1000_kWh);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_V1", data::setPul_TR405_AB_PM1000_V1);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_V2", data::setPul_TR405_AB_PM1000_V2);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_V3", data::setPul_TR405_AB_PM1000_V3);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_I1", data::setPul_TR405_AB_PM1000_I1);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_I2", data::setPul_TR405_AB_PM1000_I2);
//            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_I3", data::setPul_TR405_AB_PM1000_I3);
//
//            rtemDataList.add(data);
//
//            // 打印第一条记录的关键信息
//            System.out.println("RTEM数据解析结果:");
//            System.out.println("设备: " + data.getEquipment());
//            System.out.println("时间戳: " + data.getTimestampUTC());
//            System.out.println("TR404电压V1: " + data.getPul_TR404_AB_PM1000_V1());
//        }
//        return rtemDataList;
//    }
//
//    // 辅助方法：如果字段存在则设置值
//    // 辅助方法：从Map中获取数据并设置到对象中
//    private static void setFieldFromMap(Map<String, Map<String, String>> edgeTagDataMap,
//                                        String edgeTag,
//                                        Consumer<String> setter) {
//        if (edgeTagDataMap.containsKey(edgeTag)) {
//            String value = edgeTagDataMap.get(edgeTag).get("Data");
//            if (!"NA".equalsIgnoreCase(value)) {
//                setter.accept(value);
//            }
//        }
//    }
//
//    private static Double parseDoubleSafely(String value) {
//        try {
//            return Double.parseDouble(value.trim());
//        } catch (NumberFormatException e) {
//            System.err.println("数值解析错误: " + value);
//            return 0.0;
//        }
//    }
//
//    public static void main(String[] args) {
//        try {
//            // 修改为你的实际目录路径
//            String directoryPath = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\ems";
//    public static final String PRESSURE_PH_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\p";
//    public static final String ELECTRICITY_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\e";
//    public static final String ELECTRICITY_MS_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\ems";
//            Map<String, List<?>> results = parseAllCSVInDirectory(directoryPath);
//            System.out.println("results = " + results);
//            // System.out.println("\n=== 解析结果 ===");
//           // System.out.println("EXT3记录数: " + results.get("EXT3").size());
//          //  System.out.println("RTEM记录数: " + results.get("RTEM").size());
//        //    System.out.println("秒级记录数: " + results.get("ELCM").size());
//
//            // 示例输出前几条记录
//           // System.out.println("\nEXT3示例数据:");
//         //   results.get("EXT3").stream().limit(3).forEach(System.out::println);
//
//
//           // System.out.println("\nRTEM示例数据:");
//         //   results.get("RTEM").stream().limit(3).forEach(System.out::println);
//
//
//             System.out.println("\n秒级示例数据:");
//        //       results.get("ELCM").stream().limit(3).forEach(System.out::println);
//
//        } catch (IOException e) {
//            System.err.println("发生错误:");
//            log.error(e.toString());
//
//        }
//    }
//}