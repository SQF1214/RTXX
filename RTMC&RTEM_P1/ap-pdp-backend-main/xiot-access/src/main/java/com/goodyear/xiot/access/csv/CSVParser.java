//package com.goodyear.xiot.access.csv;
//
//import cn.hutool.json.JSON;
//import cn.hutool.json.JSONUtil;
//import com.goodyear.xiot.access.dto.PHData;
//import com.goodyear.xiot.access.kafka.PropertyPostMessage;
//import lombok.extern.slf4j.Slf4j;
//
//import java.io.*;
//import java.nio.charset.StandardCharsets;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//import java.text.ParseException;
//import java.text.SimpleDateFormat;
//import java.util.*;
//import java.util.stream.Collectors;
//@Slf4j
//public class CSVParser {
//
//    // 修改为处理目录下所有CSV文件
//    public static List<PHData> parseAllCSVInDirectory(String directoryPath) throws IOException {
//        List<PHData> allPhData = new ArrayList<>();
//
//        Path dirPath = Paths.get(directoryPath);
//
//        // 检查目录是否存在
//        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
//            throw new FileNotFoundException("目录不存在: " + directoryPath);
//        }
//
//        // 获取目录下所有CSV文件
//        List<Path> csvFiles = Files.list(dirPath)
//                .filter(path -> path.toString().toLowerCase().endsWith(".csv"))
//                .collect(Collectors.toList());
//
//        if (csvFiles.isEmpty()) {
//            System.out.println("目录中没有找到CSV文件: " + directoryPath);
//            return allPhData;
//        }
//
//        System.out.println("找到 " + csvFiles.size() + " 个CSV文件:");
//        csvFiles.forEach(System.out::println);
//
//        // 逐个解析文件
//        for (Path csvFile : csvFiles) {
//            try {
//                List<PHData> fileData = parseSingleCSV(csvFile);
//                allPhData.addAll(fileData);
//                System.out.println("成功解析文件: " + csvFile.getFileName() + " (" + fileData.size() + " 条记录)");
//            } catch (IOException e) {
//                System.err.println("解析文件出错: " + csvFile.getFileName() + " - " + e.getMessage());
//            }
//        }
//
//        return allPhData;
//    }
//
//    // 修改为处理单个文件路径对象
//    private static List<PHData> parseSingleCSV(Path csvFile) throws IOException {
//        List<PHData> phDataList = new ArrayList<>();
//
//        // 获取文件名和设备名
//        String fileName = csvFile.getFileName().toString();
//        String equipment = fileName.split("_")[0];
//
//        try (BufferedReader br = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
//            System.out.println("正在解析文件: " + fileName);
//
//            // 读取标题行确定列索引
//            String headerLine = br.readLine();
//            if (headerLine == null) {
//                throw new IOException("文件为空: " + fileName);
//            }
//
//            String[] headers = headerLine.split(";");
//            int ph1Index = -1, ph2Index = -1, dateTimeIndex = -1;
//            int e1HeadPresIndex = -1, e2HeadPresIndex = -1, e3HeadPresIndex = -1, e4HeadPresIndex = -1;
//
//            for (int i = 0; i < headers.length; i++) {
//                switch (headers[i]) {
//                    case "water_ph1": ph1Index = i; break;
//                    case "water_ph2": ph2Index = i; break;
//                    case "DateTime": dateTimeIndex = i; break;
//                    case "e1_head_pres": e1HeadPresIndex = i; break;
//                    case "e2_head_pres": e2HeadPresIndex = i; break;
//                    case "e3_head_pres": e3HeadPresIndex = i; break;
//                    case "e4_head_pres": e4HeadPresIndex = i; break;
//                }
//            }
//
//            if (ph1Index == -1 || ph2Index == -1 || dateTimeIndex == -1) {
//                throw new IOException("文件中缺少必要的列(water_ph1, water_ph2或DateTime): " + fileName);
//            }
//
//            // 处理数据行
//            String line;
//            while ((line = br.readLine()) != null) {
//                try {
//                    String[] values = line.split(";");
//
//                    // 确保有足够列
//                    if (values.length <= Math.max(Math.max(Math.max(Math.max(
//                                                    Math.max(ph1Index, ph2Index),
//                                                    dateTimeIndex),
//                                            e1HeadPresIndex),
//                                    e2HeadPresIndex),
//                            Math.max(e3HeadPresIndex, e4HeadPresIndex))) {
//                        System.err.println("忽略行(列数不足): " + line);
//                        continue;
//                    }
//
//                    Double water_ph1 = parseDoubleSafely(values[ph1Index]);
//                    Double water_ph2 = parseDoubleSafely(values[ph2Index]);
//                    String dateTime = values[dateTimeIndex].replace("_", "").trim();
//
//                    // 获取头部压力值，如果列存在
//                    Double e1HeadPres = e1HeadPresIndex != -1 ? parseDoubleSafely(values[e1HeadPresIndex]) : null;
//                    Double e2HeadPres = e2HeadPresIndex != -1 ? parseDoubleSafely(values[e2HeadPresIndex]) : null;
//                    Double e3HeadPres = e3HeadPresIndex != -1 ? parseDoubleSafely(values[e3HeadPresIndex]) : null;
//                    Double e4HeadPres = e4HeadPresIndex != -1 ? parseDoubleSafely(values[e4HeadPresIndex]) : null;
//
//                    // 创建PHData对象并设置头部压力值
//                    PHData phData = new PHData();
//                    if (e1HeadPres != null) phData.setE1HeadPres(e1HeadPres);
//                    if (e2HeadPres != null) phData.setE2HeadPres(e2HeadPres);
//                    if (e3HeadPres != null) phData.setE3HeadPres(e3HeadPres);
//                    if (e4HeadPres != null) phData.setE4HeadPres(e4HeadPres);
//                    if (equipment != null) phData.setEquipment(equipment);
//                    if (water_ph1 != null) phData.setWater_ph1(water_ph1);
//                    if (water_ph2 != null) phData.setWater_ph2(water_ph2);
//                    if (dateTime != null) phData.setDateTime(dateTime);
//
//                    phDataList.add(phData);
//
//                } catch (Exception e) {
//                    System.err.println("解析行出错: " + line + "\n错误: " + e.getMessage());
//                }
//            }
//        }
//
//        return phDataList;
//    }
//
//    private static double parseDoubleSafely(String value) {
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
//            String directoryPath = "D:\\opt\\new\\ap-pdp-backend\\xiot-access\\src\\main\\resources";
//
//            List<PHData> results = parseAllCSVInDirectory(directoryPath);
//
//            System.out.println("\n=== 解析结果 ===");
//            System.out.println("共解析 " + results.size() + " 条记录");
//            // 如需查看详细结果，可以取消下面注释
//             results.forEach(System.out::println);
//
//        } catch (IOException e) {
//            System.err.println("发生错误:");
//            log.error(e.toString());
//        }
//    }
//}