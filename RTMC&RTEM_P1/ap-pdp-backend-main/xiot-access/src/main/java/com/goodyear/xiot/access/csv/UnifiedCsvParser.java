package com.goodyear.xiot.access.csv;

import com.goodyear.xiot.access.PHDataUpdater;
import com.goodyear.xiot.access.dto.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

import javax.annotation.Resource;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;


@Slf4j
public class UnifiedCsvParser {

    @Resource
    private PHDataUpdater phDataUpdater;
    // 使用枚举定义支持的CSV类型
    private enum CsvType {
        RTMC("pul_EXT3_IOT_RTMC", "RTMC"),
        VIBRATION("pul_EXT3_IOT_VIBRATION", "VIBRATION"),
        EXT3("EXT3", "EXT3"),
        RTEM("MIX4", "RTEM"),
        ELCM("mixer-plc-1000ms-CNP04", "ELCM"),
        PLC("pul_batchoff-plc-500ms-CNP04", "PLC");

        final String filePattern;
        final String dataKey;

        CsvType(String filePattern, String dataKey) {
            this.filePattern = filePattern;
            this.dataKey = dataKey;
        }

        static CsvType fromFileName(String fileName) {
            for (CsvType type : values()) {
                if (fileName.contains(type.filePattern)) {
                    return type;
                }
            }
            return null;
        }
    }

    // 使用线程局部变量重用对象减少GC
    private static final ThreadLocal<Map<String, Integer>> HEADER_CACHE = ThreadLocal.withInitial(HashMap::new); // NOSONAR

    public static Map<String, List<?>> parseAllCSVInDirectory(String directoryPath) throws IOException {
        Path dirPath = validateDirectory(directoryPath);
        if (Files.isRegularFile(dirPath)) {
            return parseSingleCsvFile(dirPath);
        }

        Map<CsvType, List<Object>> intermediateResults = new EnumMap<>(CsvType.class);

        try (Stream<Path> stream = Files.list(dirPath).parallel()) {
            stream.filter(path -> {
                        String filename = path.getFileName().toString();
                        return filename.endsWith(".csv") && Files.isRegularFile(path);
                    })
                    .forEach(path -> {
                        // 初始化时使用线程安全的 Map 和 List
                        try {
                            CsvType type = CsvType.fromFileName(path.getFileName().toString());
                            if (type != null) {
                                // 调用处
                                List<Object> parsedData = parseCsvByType(path, type);
                                intermediateResults
                                        .computeIfAbsent(type, k -> new CopyOnWriteArrayList<>())
                                        .addAll(parsedData);
                            }
                        } catch (IOException e) {
                            log.error("解析文件出错: {}", path.getFileName(), e);
                        }
                    });
        }

        // Convert to final result
        Map<String, List<?>> finalResults = new HashMap<>();
        intermediateResults.forEach((type, data) -> finalResults.put(type.dataKey, data));
        return finalResults;
    }

    // 根据类型解析CSV
    private static List<Object> parseCsvByType(Path csvFile, CsvType type) throws IOException {
        String equipment = extractEquipmentName(csvFile);
        switch (type) {
            case EXT3: return new ArrayList<>(parseExt3CSV(csvFile, equipment));
            case RTEM: return new ArrayList<>(parseRtemCSV(csvFile, equipment));
            case ELCM: return new ArrayList<>(parseMixerCSV(csvFile, equipment));
            case RTMC: return new ArrayList<>(parseRtmcCSV(csvFile));
            case VIBRATION: return new ArrayList<>(parseVIBRATIONCSV(csvFile));
            case PLC: return new ArrayList<>(parsePlcCSV(csvFile));
            default: return Collections.emptyList();
        }
    }

    private static List<VibData> parseVIBRATIONCSV(Path csvFile) throws IOException {
        List<VibData> vibDataList = new ArrayList<>(1000); // 预分配容量
        Map<String, Integer> headerMap = HEADER_CACHE.get();
        headerMap.clear();

        try (BufferedReader br = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            // 1. 快速解析头部
            String headerLine = br.readLine();
            if (headerLine == null) return vibDataList;

            String[] headers = headerLine.split(";", -1);
            for (int i = 0; i < headers.length; i++) {
                headerMap.put(headers[i], i);
            }

            // 2. 批量处理数据行
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty()) continue;

                String[] values = line.split(";", -1);
                VibData vibData = new VibData();
                // 3. 使用预编译的字段设置方法
                setVibDataFields(vibData, headerMap, values);
                vibDataList.add(vibData);
            }
        }
        return vibDataList;
    }

    private static void setVibDataFields(VibData vibData, Map<String, Integer> headerMap, String[] values) {
        setIfPresent(headerMap, values, "time", vibData::setTime);
        setIfPresent(headerMap, values, "channel", vibData::setChannel);
        setIfPresent(headerMap, values, "location", vibData::setLocation);
        setIfPresent(headerMap, values, "result1", vibData::setResult1);
        setIfPresent(headerMap, values, "result2", vibData::setResult2);
        setIfPresent(headerMap, values, "result3", v -> vibData.setResult3(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "alarm1", v -> vibData.setAlarm1(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "alarm2", v -> vibData.setAlarm2(parseDoubleOrNull(v)));
    }

    private static List<PlcData> parsePlcCSV(Path csvFile) throws IOException {
        List<PlcData> mixerDataList = new ArrayList<>();

        try (BufferedReader br = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            String headerLine = br.readLine();
            if (headerLine == null) {
                throw new IOException("解析plc秒级 is empty: " + csvFile.getFileName());
            }
            //     log.info("解析秒级MixerCSV");

            // Split headers by comma (CSV format)
            String[] headers = headerLine.split(",");
            Map<String, Integer> headerMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                headerMap.put(headers[i], i);
            }

            String line;
            while ((line = br.readLine()) != null) {
                try {
                    String[] values = line.split(",");
                    PlcData mixerData = new PlcData();
                    if (headerMap.containsKey("StockTemp_Laydown")) {
                        mixerData.setStockTempLaydown(parseDoubleSafely(values[headerMap.get("StockTemp_Laydown")]));
                    }
                    if (headerMap.containsKey("StockTemp_Takeaway")) {
                        mixerData.setStockTempTakeaway(parseDoubleSafely(values[headerMap.get("StockTemp_Takeaway")]));
                    }
                    if (headerMap.containsKey("mytyme")) {
                        mixerData.setTimestamp(parseLongSafely(values[headerMap.get("mytyme")]));
                    }

                    mixerDataList.add(mixerData);
                } catch (Exception e) {
                    System.err.println("Error parsing line: " + line + "\nError: " + e.getMessage());
                }
            }
        }
        return mixerDataList;
    }

    // 新增：RTMC数据解析方法
    private static List<ExtRtmcData> parseRtmcCSV(Path csvFile) throws IOException {
        List<ExtRtmcData> rtmcDataList = new ArrayList<>();
        Map<String, Integer> headerMap = HEADER_CACHE.get();
        headerMap.clear();

        // 定义时间戳格式，需要与CSV文件中的格式匹配
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss zzz yyyy", Locale.US);

        try (BufferedReader br = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            // 1. 快速解析头部
            String headerLine = br.readLine();
            if (headerLine == null) {
                log.warn("RTMC CSV文件为空: {}", csvFile.getFileName());
                return rtmcDataList;
            }

            // 使用分号作为分隔符
            String[] headers = headerLine.split(";", -1);
            for (int i = 0; i < headers.length; i++) {
                headerMap.put(headers[i], i);
            }

            // 2. 批量处理数据行
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty()) continue;

                String[] values = line.split(";", -1);
                ExtRtmcData rtmcData = new ExtRtmcData();

                // 3. 使用表头映射和值来设置对象字段
                try {
                    setRtmcDataFields(rtmcData, headerMap, values, formatter);
                    rtmcDataList.add(rtmcData);
                } catch (Exception e) {
                    log.error("解析RTMC CSV文件中的行出错: {}, 行内容: {}", csvFile.getFileName(), line, e);
                    // 可以在这里选择是跳过还是继续
                }
            }
        }
        return rtmcDataList;
    }

    // 新增：用于设置ExtRtmcData字段的辅助方法
    private static void setRtmcDataFields(ExtRtmcData data, Map<String, Integer> headerMap, String[] values, DateTimeFormatter formatter) {
        // 使用 Lambda 表达式和辅助方法设置字段，增强可读性和健壮性
        setFloatIfPresent(headerMap, values, "hydrualic_station_temperature", data::setHydrualicStationTemperature);
        setFloatIfPresent(headerMap, values, "e43_cabinet_incoming_voltage_a", data::setE43CabinetIncomingVoltageA);
        setFloatIfPresent(headerMap, values, "e43_cabinet_incoming_voltage_b", data::setE43CabinetIncomingVoltageB);
        setFloatIfPresent(headerMap, values, "e43_cabinet_incoming_voltage_c", data::setE43CabinetIncomingVoltageC);
        setFloatIfPresent(headerMap, values, "e42_cabinet_incoming_voltage_a", data::setE42CabinetIncomingVoltageA);
        setFloatIfPresent(headerMap, values, "e42_cabinet_incoming_voltage_b", data::setE42CabinetIncomingVoltageB);
        setFloatIfPresent(headerMap, values, "e42_cabinet_incoming_voltage_c", data::setE42CabinetIncomingVoltageC);

        setFloatIfPresent(headerMap, values, "cooling_line_conveyor_speed", data::setCooling_line_conveyor_speed);
        setFloatIfPresent(headerMap, values, "decline_conveyor_speed", data::setDecline_conveyor_speed);
        setFloatIfPresent(headerMap, values, "diverter_conveyor_speed", data::setDiverter_conveyor_speed);
        setFloatIfPresent(headerMap, values, "lmac2c_conveyor_speed", data::setLmac2c_conveyor_speed);
        setFloatIfPresent(headerMap, values, "overhead_conveyor_speed", data::setOverhead_conveyor_speed);
        setFloatIfPresent(headerMap, values, "wind_up_approach_conveyor_speed", data::setWind_up_approach_conveyor_speed);


        setFloatIfPresent(headerMap, values, "btm_ext_gearbox_oil_flow", data::setBtm_ext_gearbox_oil_flow);
        setFloatIfPresent(headerMap, values, "lower_mid_ext_gearbox_oil_flow", data::setLower_mid_ext_gearbox_oil_flow);
        setFloatIfPresent(headerMap, values, "upper_mid_ext_gearbox_oil_flow", data::setUpper_mid_ext_gearbox_oil_flow);
        setFloatIfPresent(headerMap, values, "top_ext_gearbox_oil_flow", data::setTop_ext_gearbox_oil_flow);
        setFloatIfPresent(headerMap, values, "btm_ext_gearbox_oil_pressure", data::setBtm_ext_gearbox_oil_pressure);
        setFloatIfPresent(headerMap, values, "lower_mid_ext_gearbox_oil_pressure", data::setLower_mid_ext_gearbox_oil_pressure);
        setFloatIfPresent(headerMap, values, "upper_mid_ext_gearbox_oil_pressure", data::setUpper_mid_ext_gearbox_oil_pressure);
        setFloatIfPresent(headerMap, values, "top_ext_gearbox_oil_pressure", data::setTop_ext_gearbox_oil_pressure);

        // 设置时间戳，需要特殊处理
        Integer timestampIndex = headerMap.get("timestamp");
        if (timestampIndex != null && timestampIndex < values.length && values[timestampIndex] != null) {
            String timestampStr = values[timestampIndex].trim();
            if (!timestampStr.isEmpty()) {
                try {
                    String formattedDateTime = LocalDateTime.parse(timestampStr, formatter).format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
                    data.setTimestamp(formattedDateTime);
                } catch (Exception e) {
                    log.error("时间戳解析失败: {}", timestampStr, e);
                }
            }
        }
    }

    // 优化后的EXT3解析
    private static List<PHData> parseExt3CSV(Path csvFile, String equipment) throws IOException {
        List<PHData> phDataList = new ArrayList<>(1000); // 预分配容量
        Map<String, Integer> headerMap = HEADER_CACHE.get();
        headerMap.clear();

        try (BufferedReader br = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            // 1. 快速解析头部
            String headerLine = br.readLine();
            if (headerLine == null) return phDataList;

            String[] headers = headerLine.split(";", -1);
            for (int i = 0; i < headers.length; i++) {
                headerMap.put(headers[i], i);
            }

            // 2. 批量处理数据行
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty()) continue;

                String[] values = line.split(";", -1);
                PHData phData = new PHData();
                phData.setEquipment(equipment);

                // 3. 使用预编译的字段设置方法
                setPhDataFields(phData, headerMap, values);
                phDataList.add(phData);
            }
        }
        return phDataList;
    }

    // 预编译的字段设置方法
    private static void setPhDataFields(PHData phData, Map<String, Integer> headerMap, String[] values) {
        setIfPresent(headerMap, values, "water_ph1_rt", v -> phData.setWater_ph1(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "water_ph2_rt", v -> phData.setWater_ph2(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "DateTime", v -> phData.setDateTime(v.replace("_", "").trim()));
        setIfPresent(headerMap, values, "e1_head_pres_rt", v -> phData.setE1HeadPres(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "e2_head_pres_rt", v -> phData.setE2HeadPres(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "e3_head_pres_rt", v -> phData.setE3HeadPres(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "e4_head_pres_rt", v -> phData.setE4HeadPres(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "e1_current_rt", v -> phData.setE1Current(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "e2_current_rt", v -> phData.setE2Current(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "e3_current_rt", v -> phData.setE3Current(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "e4_current_rt", v -> phData.setE4Current(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "Line_in_prod_rt", v -> phData.setLine_in_prod(parseLongSafely(v)));
        setIfPresent(headerMap, values, "Pcode_rt", phData::setPcode);
        setIfPresent(headerMap, values, "prod_speed_takeaway_rt", v -> phData.setProd_speed_takeaway(parseDoubleOrNull(v)));

//        setIfPresent(headerMap, values, "Windupoh_ref_rt", v -> phData.setWindupoh(parseDoubleOrNull(v)));
//        setIfPresent(headerMap, values, "Cutting_ref_rt", v -> phData.setCutting(parseDoubleOrNull(v)));
//        setIfPresent(headerMap, values, "windupapproach_ref_rt", v -> phData.setWindupapproach(parseDoubleOrNull(v)));
//        setIfPresent(headerMap, values, "blowoff2_ref_rt", v -> phData.setBlowoff2(parseDoubleOrNull(v)));
//        setIfPresent(headerMap, values, "decline_ref_rt", v -> phData.setDecline(parseDoubleOrNull(v)));
//        setIfPresent(headerMap, values, "cooling2_ref_rt", v -> phData.setCooling2(parseDoubleOrNull(v)));

        setIfPresent(headerMap, values, "windupoh_rt", v -> phData.setWindupoh(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "windupapproach_rt", v -> phData.setWindupapproach(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "blowoff2_rt", v -> phData.setBlowoff2(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "cutting_rt", v -> phData.setCutting(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "decline_rt", v -> phData.setDecline(parseDoubleOrNull(v)));
        setIfPresent(headerMap, values, "cooling2_rt", v -> phData.setCooling2(parseDoubleOrNull(v)));
    }
    private static Double parseDoubleOrNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Generic field setter method (now accepts String[] instead of Object[])
    private static void setIfPresent(
            Map<String, Integer> headerMap,
            String[] values,
            String field,
            Consumer<String> setter
    ) {
        Integer index = headerMap.get(field);
        if (index != null && index < values.length && values[index] != null) {
            setter.accept(values[index]);
        }
    }
    private static void setLongIfPresent(
            Map<String, Integer> headerMap,
            String[] values,
            String field,
            Consumer<Long> setter) {
        Integer index = headerMap.get(field);
        if (index != null && index < values.length && values[index] != null && !values[index].trim().isEmpty()) {
            try {
                setter.accept(Long.parseLong(values[index].trim()));
            } catch (NumberFormatException e) {
                log.warn("数值解析警告: 字段 '{}' 的值 '{}' 无法转换为长整型", field, values[index]);
            }
        }
    }
    // 优化后的RTEM解析
    private static List<RtemData> parseRtemCSV(Path csvFile, String equipment) throws IOException {
        List<RtemData> rtemDataList = new ArrayList<>(1); // RTEM通常一个文件一个数据对象

        try (Reader reader = Files.newBufferedReader(csvFile);
             CSVParser parser = new CSVParser(reader,
                     CSVFormat.DEFAULT
                             .withDelimiter(';')
                             .withIgnoreEmptyLines()
                             .withFirstRecordAsHeader())) {

//            // 1. 使用流式处理减少中间集合
//            Map<String, Map<String, String>> edgeTagDataMap = parser.stream()
//                    .collect(Collectors.toMap(
//                            record -> record.get("EdgeTag"),
//                            record -> {
//                                Map<String, String> data = new HashMap<>(3);
//                                data.put("Data", record.get("Data"));
//                                data.put("TimestampUTC", record.get("TimestampUTC"));
//                                data.put("unit", record.get("unit"));
//                                return data;
//                            }
//                    ));
            // 1. 使用流式处理，并过滤掉 EdgeTag 为空或null的记录
            Map<String, Map<String, String>> edgeTagDataMap = parser.stream()
                    .filter(record -> record.isSet("EdgeTag") && !record.get("EdgeTag").isEmpty())
                    .collect(Collectors.toMap(
                            record -> record.get("EdgeTag"),
                            record -> {
                                Map<String, String> data = new HashMap<>(3);
                                data.put("Data", record.get("Data"));
                                data.put("TimestampUTC", record.get("TimestampUTC"));
                                data.put("unit", record.get("unit"));
                                return data;
                            }
                    ));
            // 2. 创建并填充数据对象
            RtemData data = new RtemData();
            data.setEquipment(equipment);

            if (!edgeTagDataMap.isEmpty()) {
                data.setTimestampUTC(edgeTagDataMap.values().iterator().next().get("TimestampUTC"));
            }

            // 3. 使用反射批量设置字段（或保持原有方式）
            // 设置所有可能存在的字段
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_kWh_E0", data::setPul_TR402_AB_PM3000_kWh_E0);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_kWh_E3", data::setPul_TR402_AB_PM3000_kWh_E3);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_kWh_E6", data::setPul_TR402_AB_PM3000_kWh_E6);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_kWh_E9", data::setPul_TR402_AB_PM3000_kWh_E9);

            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_V1", data::setPul_TR402_AB_PM3000_V1);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_V2", data::setPul_TR402_AB_PM3000_V2);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_V3", data::setPul_TR402_AB_PM3000_V3);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_I1", data::setPul_TR402_AB_PM3000_I1);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_I2", data::setPul_TR402_AB_PM3000_I2);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_I3", data::setPul_TR402_AB_PM3000_I3);




            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1);
            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V2", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V2);
            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V3", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V3);
            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I1", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I1);
            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I2", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I2);
            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I3", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I3);
            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_kWh", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_kWh);

            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_V1", data::setPul_TR404_AB_PM1000_V1);
            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_V2", data::setPul_TR404_AB_PM1000_V2);
            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_V3", data::setPul_TR404_AB_PM1000_V3);
            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_I1", data::setPul_TR404_AB_PM1000_I1);
            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_I2", data::setPul_TR404_AB_PM1000_I2);
            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_I3", data::setPul_TR404_AB_PM1000_I3);
            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_kWh", data::setPul_TR404_AB_PM1000_kWh);

            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_kWh", data::setPul_TR405_AB_PM1000_kWh);
            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_V1", data::setPul_TR405_AB_PM1000_V1);
            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_V2", data::setPul_TR405_AB_PM1000_V2);
            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_V3", data::setPul_TR405_AB_PM1000_V3);
            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_I1", data::setPul_TR405_AB_PM1000_I1);
            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_I2", data::setPul_TR405_AB_PM1000_I2);
            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_I3", data::setPul_TR405_AB_PM1000_I3);

            setFieldFromMap(edgeTagDataMap, "Pul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer", data::setPul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer);
            setFieldFromMap(edgeTagDataMap, "Pul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate", data::setPul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate);
            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_CA_Pipeline_AB_CL_Totalizer", data::setPul_Mixer4_CA_Pipeline_AB_CL_Totalizer);
            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_CA_Pipeline_AB_CL_Flowrate", data::setPul_Mixer4_CA_Pipeline_AB_CL_Flowrate);

            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_TCU_Steam_AB_CL_Flowrate", data::setPul_Mixer4_TCU_Steam_AB_CL_Flowrate);
            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_TCU_Steam_AB_CL_Totalizer", data::setPul_Mixer4_TCU_Steam_AB_CL_Totalizer);

            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_Floor1_Humidity_AB_CL_RH", data::setPul_Mixer4_Floor1_Humidity_AB_CL_RH);
            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_Floor1_Temperature_AB_CL_T", data::setPul_Mixer4_Floor1_Temperature_AB_CL_T);
            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_Floor2_Humidity_AB_CL_RH", data::setPul_Mixer4_Floor2_Humidity_AB_CL_RH);
            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_Floor2_Temperature_AB_CL_T", data::setPul_Mixer4_Floor2_Temperature_AB_CL_T);
            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_Floor3_Humidity_AB_CL_RH", data::setPul_Mixer4_Floor3_Humidity_AB_CL_RH);
            setFieldFromMap(edgeTagDataMap, "Pul_Mixer4_Floor3_Temperature_AB_CL_T", data::setPul_Mixer4_Floor3_Temperature_AB_CL_T);


            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_Current_unbalance", data::setPul_TR405_AB_PM1000_Current_unbalance);
            setFieldFromMap(edgeTagDataMap, "Pul_TR405_AB_PM1000_Voltage_unbalance", data::setPul_TR405_AB_PM1000_Voltage_unbalance);
            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_Current_unbalance", data::setPul_TR404_AB_PM1000_Current_unbalance);
            setFieldFromMap(edgeTagDataMap, "Pul_TR404_AB_PM1000_Voltage_unbalance", data::setPul_TR404_AB_PM1000_Voltage_unbalance);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_Current_unbalance", data::setPul_TR402_AB_PM3000_Current_unbalance);
            setFieldFromMap(edgeTagDataMap, "Pul_TR402_AB_PM3000_Voltage_unbalance", data::setPul_TR402_AB_PM3000_Voltage_unbalance);
            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Current_unbalance", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Current_unbalance);
            setFieldFromMap(edgeTagDataMap, "Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Voltage_unbalance", data::setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Voltage_unbalance);

            rtemDataList.add(data);
        }
       rtemDataList = rtemDataList.stream()
                .filter(data -> data.getTimestampUTC() != null)
                .collect(Collectors.toList());
        return rtemDataList;
    }

    // 提取设备名的优化方法
    private static String extractEquipmentName(Path csvFile) {
        String fileName = csvFile.getFileName().toString();
        int underscoreIndex = fileName.indexOf('_');
        return underscoreIndex > 0 ? fileName.substring(0, underscoreIndex) : "unknown";
    }

    private static void setFieldFromMap(Map<String, Map<String, String>> edgeTagDataMap,
                                        String edgeTag,
                                        Consumer<String> setter) {
        if (edgeTagDataMap.containsKey(edgeTag)) {
            String value = edgeTagDataMap.get(edgeTag).get("Data");
            if (!"NA".equalsIgnoreCase(value)) {
                setter.accept(value);
            }
        }
    }
        private static List<ElcMsData> parseMixerCSV(Path csvFile, String equipment) throws IOException {
        List<ElcMsData> mixerDataList = new ArrayList<>();

        try (BufferedReader br = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            String headerLine = br.readLine();
            if (headerLine == null) {
                throw new IOException("解析秒级 is empty: " + csvFile.getFileName());
            }
       //     log.info("解析秒级MixerCSV");

            // Split headers by comma (CSV format)
            String[] headers = headerLine.split(",");
            Map<String, Integer> headerMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                headerMap.put(headers[i], i);
            }

            String line;
            while ((line = br.readLine()) != null) {
                try {
                    String[] values = line.split(",");
                    ElcMsData mixerData = new ElcMsData();
                    mixerData.setEquipment(equipment);

                    if (headerMap.containsKey("Batch_BatchNum")) {
                        mixerData.setBatchNum(parseIntSafely(values[headerMap.get("Batch_BatchNum")]));
                    }
                    if (headerMap.containsKey("Batch_ChargeTime")) {
                        mixerData.setChargeTime(parseDoubleSafely(values[headerMap.get("Batch_ChargeTime")]));
                    }
                    if (headerMap.containsKey("Batch_Energy")) {
                        mixerData.setBatchEnergy(parseDoubleSafely(values[headerMap.get("Batch_Energy")]));
                    }
                    if (headerMap.containsKey("Batch_DischargeTime")) {
                        mixerData.setDischargeTime(parseDoubleSafely(values[headerMap.get("Batch_DischargeTime")]));
                    }
                    if (headerMap.containsKey("Mixer_Power")) {
                        mixerData.setMixerPower(parseDoubleSafely(values[headerMap.get("Mixer_Power")]));
                    }
                    if (headerMap.containsKey("Recipe_CompoundName")) {
                        mixerData.setCompoundName(values[headerMap.get("Recipe_CompoundName")].trim());
                    }
                    if (headerMap.containsKey("Recipe_CompoundRev")) {
                        mixerData.setCompoundRev(parseIntSafely(values[headerMap.get("Recipe_CompoundRev")]));
                    }
                    //Recipe_RunNum
                    if (headerMap.containsKey("Recipe_RunNum")) {
                        mixerData.setRunNum(parseLongSafely(values[headerMap.get("Recipe_RunNum")]));
                    }
                    if (headerMap.containsKey("mytyme")) {
                        mixerData.setTimestamp(parseLongSafely(values[headerMap.get("mytyme")]));
                    }

                    mixerDataList.add(mixerData);
                } catch (Exception e) {
                    System.err.println("Error parsing line: " + line + "\nError: " + e.getMessage());
                }
            }
        }
        return mixerDataList;
    }
    private static Integer parseIntSafely(String value) {
        try {
            return value == null || value.isEmpty() ? null : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Long parseLongSafely(String value) {
        try {
            return value == null || value.isEmpty() ? null : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
    private static Double parseDoubleSafely(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            System.err.println("数值解析错误: " + value);
            return 0.0;
        }
    }
    public static Path validateDirectory(String directoryPath) throws IOException {
        // 路径标准化处理，处理URL编码问题
        String decodedPath = directoryPath;
        try {
            decodedPath = java.net.URLDecoder.decode(directoryPath, "UTF-8");
        } catch (Exception e) {
            // 如果解码失败，使用原始路径
        }
        
        Path dirPath = Paths.get(decodedPath)
                .normalize()
                .toAbsolutePath();

        // 棑查是否存在
        if (!Files.exists(dirPath)) {
            throw new IOException(String.format(
                    "目录不存在 [路径: %s, 工作目录: %s]",
                    dirPath,
                    Paths.get("").toAbsolutePath()
            ));
        }

        // 检查是否是目录，如果不是目录但是是文件，则返回文件的父目录
        if (!Files.isDirectory(dirPath)) {
            // 如果是文件，返回其父目录
            Path parentPath = dirPath.getParent();
            if (parentPath != null && Files.exists(parentPath) && Files.isDirectory(parentPath)) {
                return parentPath.toRealPath();
            } else {
                throw new IOException("路径不是目录: " + dirPath);
            }
        }

        // 检查可读性
        if (!Files.isReadable(dirPath)) {
            throw new IOException(String.format(
                    "目录不可读 [路径: %s, 权限: %s]",
                    dirPath,
                    Files.getPosixFilePermissions(dirPath)
            ));
        }

        // 解析符号链接（可选）
        try {
            return dirPath.toRealPath();
        } catch (IOException e) {
            throw new IOException("解析真实路径失败: " + dirPath, e);
        }
    }
    private static Map<String, List<?>> parseSingleCsvFile(Path csvFile) throws IOException {
        Map<String, List<?>> results = new HashMap<>();
        String fileName = csvFile.getFileName().toString();
        String equipment = fileName.split("_")[1]; // 提取设备名

        if (fileName.toLowerCase().contains("ext3")) {
            if (fileName.contains("pul_EXT3_IOT_RTMC")) {
                results.put("RTMC", parseRtmcCSV(csvFile));
            }else {
                results.put("EXT3", parseExt3CSV(csvFile, equipment));
            }

        } else if (fileName.toLowerCase().contains("mix4")) {
            results.put("RTEM", parseRtemCSV(csvFile, equipment));
        }
        else if (fileName.equals("mixer-plc-1000ms-CNP04")) {
            results.put("ELCM", parseMixerCSV(csvFile, equipment));
        }
        else {
            log.warn("无法识别的文件类型: {}", fileName);
        }
        return results;
    }
    // 新增：用于安全解析Float的辅助方法
    private static void setFloatIfPresent(
            Map<String, Integer> headerMap,
            String[] values,
            String field,
            Consumer<Float> setter) {
        Integer index = headerMap.get(field);
        if (index != null && index < values.length && values[index] != null && !values[index].trim().isEmpty()) {
            try {
                setter.accept(Float.parseFloat(values[index].trim()));
            } catch (NumberFormatException e) {
                log.warn("数值解析警告: 字段 '{}' 的值 '{}' 无法转换为浮点数", field, values[index]);
            }
        }
    }
        public static void main(String[] args) {
        try {
            // 修改为你的实际目录路径
         //  String directoryPath = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\p";
            //String directoryPath = "D:\\s3\\p2";
            String directoryPath = "D:\\s3\\vib";
           // String directoryPath = "D:\\s3\\plc";
           // String directoryPath = "D:\\s3\\p";
            Map<String, List<?>> results = parseAllCSVInDirectory(directoryPath);
       //     System.out.println("results = " + results);
            // System.out.println("\n=== 解析结果 ===");
          //  System.out.println("EXT3记录数: " + results.get("EXT3").size());
        //    System.out.println("RTEM记录数: " + results.get("RTEM").size());
        //    System.out.println("秒级记录数: " + results.get("ELCM").size());

            // 示例输出前几条记录
           // System.out.println("\nEXT3示例数据:");
         //   results.get("EXT3").stream().limit(30).forEach(System.out::println);


           // System.out.println("\nRTEM示例数据:");
          //  results.get("RTEM").stream().limit(20).forEach(System.out::println);
            //results.get("PLC").stream().limit(10).forEach(System.out::println);
            results.get("VIBRATION").stream().limit(20).forEach(System.out::println);


           //  System.out.println("\n秒级示例数据:");
          //     results.get("ELCM").stream().limit(3).forEach(System.out::println);

        } catch (IOException e) {
            log.error(e.toString());
        }
    }
}