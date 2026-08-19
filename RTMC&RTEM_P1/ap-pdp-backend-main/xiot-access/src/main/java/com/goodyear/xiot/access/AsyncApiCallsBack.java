//package com.goodyear.xiot.access;
//
//import cn.hutool.json.JSONUtil;
//import com.goodyear.xiot.access.csv.UnifiedCsvParser;
//import com.goodyear.xiot.access.dto.PHData;
//import com.goodyear.xiot.access.dto.RtemData;
//import com.goodyear.xiot.access.kafka.Channels;
//import com.goodyear.xiot.access.kafka.KafkaBatchSender;
//import com.goodyear.xiot.access.kafka.PropertyPostMessage;
//import com.goodyear.xiot.access.mapper.RedshiftMapper;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.kafka.core.KafkaTemplate;
//import org.springframework.stereotype.Component;
//
//import javax.annotation.Resource;
//import java.io.IOException;
//import java.lang.reflect.Method;
//import java.text.ParseException;
//import java.text.SimpleDateFormat;
//import java.util.*;
//
//@Component
//public class AsyncApiCalls {
//    private static final Logger log = LoggerFactory.getLogger(AsyncApiCalls.class);
//    private final KafkaTemplate<String, String> kafkaTemplate;
//    private final String propertyPostkafkaTopic;
//    @Resource
//    private RedshiftMapper redshiftMapper;
//    @Resource
//    private PHDataUpdater phDataUpdater;
//
//    public AsyncApiCalls(KafkaTemplate<String, String> kafkaTemplate) {
//        this.kafkaTemplate = kafkaTemplate;
//        this.propertyPostkafkaTopic = Channels.PROPERTY_POST_CHANNEL;
//    }
//
//    public void postPropertyData() {
//        // 初始化发送器
//        KafkaBatchSender sender = new KafkaBatchSender(kafkaTemplate, propertyPostkafkaTopic);
//        // 获取要发送的数据
//        String directoryPath = "/main/backend-frontend/access/"; // 改为实际路径
//        //String directoryPath = "D:\\opt\\new\\ap-pdp-backend\\xiot-access\\src\\main\\resources";
//        try {
//            Map<String, List<?>> stringListMap = UnifiedCsvParser.parseAllCSVInDirectory(directoryPath);
//            List<PropertyPostMessage> sendData = getSendDataEXT(stringListMap);
//            // 发送数据
//            List<PropertyPostMessage> propertyPostMessages = handleDataPress(sendData);
//            //System.out.println("propertyPostMessages = " + propertyPostMessages);
//            List<PropertyPostMessage> sendDataEMIX = getSendDataEMIX(stringListMap);
//            propertyPostMessages.addAll(sendDataEMIX);
//            sender.sendBatch(propertyPostMessages);
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//    }
//
//    private   List<PropertyPostMessage>  getSendDataEMIX(Map<String, List<?>> stringListMap) {
//        List<PropertyPostMessage> data = new ArrayList<>();
//        // 1. 获取并检查数据
//        List<RtemData> rtemDataList = new ArrayList<>();
//
//        //phDataList = CSVParser.parseAllCSVInDirectory(directoryPath);
//        rtemDataList = (List<RtemData>)stringListMap .get("RTEM");
//        if (rtemDataList.isEmpty()) {
//            log.warn("CSV解析结果为空");
//            return data;
//        }
//
//        // 2. 转换数据
//        for (RtemData rtemData : rtemDataList) {
//            try {
//                // 处理电力值值
//                //P-M-4-Electricity-TR402
//                data.addAll(createAllElectricityMessages(rtemData));
//            } catch (Exception e) {
//                log.error("转换数据失败: {}", rtemData, e);
//            }
//        }
//        return data;
//    }
//    /**
//     * 创建所有电力设备的属性消息列表
//     */
//    private static List<PropertyPostMessage> createAllElectricityMessages(RtemData rtemData) {
//        List<PropertyPostMessage> messages = new ArrayList<>();
//
//        // 添加TR401的消息
//        messages.addAll(createElectricityMessagesForDevice(rtemData, "TR401",
//                "MIXING_CONTROLROOM4_4HV2_AB_CL"));
//
//        // 添加TR402的消息
//        messages.addAll(createTR402KwhMessage(rtemData));
//
//        // 添加TR404的消息
//        messages.addAll(createElectricityMessagesForDevice(rtemData, "TR404",
//                "AB_PM1000"));
//
//        // 添加TR405的消息
//        messages.addAll(createElectricityMessagesForDevice(rtemData, "TR405",
//                "AB_PM1000"));
//
//        return messages;
//    }
//    /**
//     * 特殊处理TR402的kWh读数（E9+E6+E3+E0拼接）
//     */
//    /**
//     * 特殊处理TR402的kWh读数（E6+E3+E0拼接）
//     */
//    private static List<PropertyPostMessage> createTR402KwhMessage(RtemData rtemData) {
//        List<PropertyPostMessage> messages = new ArrayList<>();
//        String deviceNo = "P-M-4-Electricity-TR402";
//
//        try {
//            // 获取四个部分的读数
//            String e9 = rtemData.getPul_TR402_AB_PM3000_kWh_E9(); // 此示例中为0，可以忽略
//            String e6 = rtemData.getPul_TR402_AB_PM3000_kWh_E6(); // 87
//            String e3 = rtemData.getPul_TR402_AB_PM3000_kWh_E3(); // 807
//            String e0 = rtemData.getPul_TR402_AB_PM3000_kWh_E0(); // 19
//
//            // 拼接完整的kWh读数（E6 + E3 + E0）
//            String combinedKwh = (e6 != null ? e6 : "") +
//                    (e3 != null ? e3 : "") +
//                    (e0 != null ? e0 : "");
//
//            // 创建kWh消息
//            messages.add(createSingleMetricMessage(deviceNo, "KWH", combinedKwh, rtemData));
//
//            // 同时添加其他基础指标（根据图片中的字段）
////            messages.add(createSingleMetricMessage(deviceNo, "V", rtemData.getPul_TR402_AB_PM3000_V(), rtemData));
////            messages.add(createSingleMetricMessage(deviceNo, "I", rtemData.getPul_TR402_AB_PM3000_I(), rtemData));
////            messages.add(createSingleMetricMessage(deviceNo, "KW", rtemData.getPul_TR402_AB_PM3000_kW(), rtemData));
////            messages.add(createSingleMetricMessage(deviceNo, "PF", rtemData.getPul_TR402_AB_PM3000_PF(), rtemData));
//
//        } catch (Exception e) {
//            System.err.println("为TR402创建消息时出错: " + e.getMessage());
//        }
//
//        return messages;
//    }
//    /**
//     * 为指定设备创建电力属性消息
//     * @param deviceType 设备类型 TR401/TR402/TR404/TR405
//     * @param fieldPrefix 字段前缀
//     */
//    private static List<PropertyPostMessage> createElectricityMessagesForDevice(
//            RtemData rtemData, String deviceType, String fieldPrefix) {
//
//        List<PropertyPostMessage> messages = new ArrayList<>();
//        String deviceNo = "P-M-4-Electricity-" + deviceType;
//
//        try {
//            // 获取反射方法
//            Method getV1 = rtemData.getClass().getMethod("getPul_" + deviceType + "_" + fieldPrefix + "_Elec_V1");
//            Method getV2 = rtemData.getClass().getMethod("getPul_" + deviceType + "_" + fieldPrefix + "_Elec_V2");
//            Method getV3 = rtemData.getClass().getMethod("getPul_" + deviceType + "_" + fieldPrefix + "_Elec_V3");
//            Method getI1 = rtemData.getClass().getMethod("getPul_" + deviceType + "_" + fieldPrefix + "_Elec_I1");
//            Method getI2 = rtemData.getClass().getMethod("getPul_" + deviceType + "_" + fieldPrefix + "_Elec_I2");
//            Method getI3 = rtemData.getClass().getMethod("getPul_" + deviceType + "_" + fieldPrefix + "_Elec_I3");
//            Method getKwh = rtemData.getClass().getMethod("getPul_" + deviceType + "_" + fieldPrefix + "_Elec_kWh");
//
//            // 电压值
//            String v1 = (String) getV1.invoke(rtemData);
//            String v2 = (String) getV2.invoke(rtemData);
//            String v3 = (String) getV3.invoke(rtemData);
//
//            // 电流值
//            String i1 = (String) getI1.invoke(rtemData);
//            String i2 = (String) getI2.invoke(rtemData);
//            String i3 = (String) getI3.invoke(rtemData);
//
//            // 电量值
//            String kwh = (String) getKwh.invoke(rtemData);
//
//            // 添加各相数据
//            messages.add(createSingleMetricMessage(deviceNo, "V1", v1, rtemData));
//            messages.add(createSingleMetricMessage(deviceNo, "V2", v2, rtemData));
//            messages.add(createSingleMetricMessage(deviceNo, "V3", v3, rtemData));
//            messages.add(createSingleMetricMessage(deviceNo, "I1", i1, rtemData));
//            messages.add(createSingleMetricMessage(deviceNo, "I2", i2, rtemData));
//            messages.add(createSingleMetricMessage(deviceNo, "I3", i3, rtemData));
//            messages.add(createSingleMetricMessage(deviceNo, "KWH", kwh, rtemData));
//
//            // 计算并添加平均值
//            if (isNumeric(v1) && isNumeric(v2) && isNumeric(v3)) {
//                double avgV = (Double.parseDouble(v1) + Double.parseDouble(v2) + Double.parseDouble(v3)) / 3;
//                messages.add(createSingleMetricMessage(deviceNo, "V", String.valueOf(avgV), rtemData));
//            }
//
//            if (isNumeric(i1) && isNumeric(i2) && isNumeric(i3)) {
//                double avgI = (Double.parseDouble(i1) + Double.parseDouble(i2) + Double.parseDouble(i3)) / 3;
//                messages.add(createSingleMetricMessage(deviceNo, "I", String.valueOf(avgI), rtemData));
//            }
//
//        } catch (Exception e) {
//            System.err.println("为设备" + deviceType + "创建消息时出错: " + e.getMessage());
//        }
//
//        return messages;
//    }
//
//    /**
//     * 创建单个指标的属性消息
//     */
//    private static PropertyPostMessage createSingleMetricMessage(
//            String deviceNo, String metricSuffix, String value, RtemData rtemData) {
//
//        Map<String, Object> properties = new HashMap<>();
//        properties.put("metric", deviceNo + "-" + metricSuffix);
//        properties.put("value", value);
//
//        return buildCommonMessageElc(deviceNo, "Electricity", properties, rtemData);
//    }
//
//    /**
//     * 检查字符串是否为数字
//     */
//    private static boolean isNumeric(String str) {
//        if (str == null || str.isEmpty()) {
//            return false;
//        }
//        try {
//            Double.parseDouble(str);
//            return true;
//        } catch (NumberFormatException e) {
//            return false;
//        }
//    }
////    private List<PropertyPostMessage> handleDataPH(List<PropertyPostMessage> sendData) {
////        for (PropertyPostMessage sendDatum : sendData) {
////            Map<String, Object> properties = sendDatum.getProperties();
////            properties.put("subPartName", "PH WATER SYSTEM NALCO");
////            properties.put("plant", "A7VO");
////            properties.put("mu", "MEC");
////            properties.put("area", "EXT");
////            properties.put("equipmentName", "EXTRU03");
////            properties.put("equipmentPartName", "COOLLINE");
////        }
////        return sendData;
////    }
//
//    private static List<PropertyPostMessage> handleDataPress(List<PropertyPostMessage> sendData) {
//        for (PropertyPostMessage sendDatum : sendData) {
//            String deviceNo = sendDatum.getDeviceNo();
//            Map<String, Object> properties = sendDatum.getProperties();
//
//            // 根据传感器ID设置不同的属性
//            switch (deviceNo) {
//                case "P-E-3-TE-Pressure":
//                    properties.put("subPartName", "TOP EXTRUDER");
//                    properties.put("equipmentPartName", "EXTRLDER");
//                    break;
//                case "P-E-3-UME-Pressure": // 注意：图片中有两个相同ID，实际应有区分
//                    properties.put("equipmentPartName", "EXTRLDER");
//                    properties.put("subPartName", "UPPER MIDDLE EXTRUDR");
//                    break;
//                case "P-E-3-LME-Pressure": // 假设修正后的Lower Middle ID
//                    properties.put("subPartName", "LOWER MIDDLE EXTRUDR");
//                    properties.put("equipmentPartName", "EXTRLDER");
//                    break;
//                case "P-E-3-BE-Pressure":
//                    properties.put("subPartName", "BOTTOM EXTRUDER");
//                    properties.put("equipmentPartName", "EXTRLDER");
//                    break;
//
//                case "P-E-3-PH-1":
//                case "P-E-3-PH-2":
//                    properties.put("subPartName", "PH WATER SYSTEM NALCO");
//                    properties.put("equipmentPartName", "COOLLINE");
//                    break;
//                default:
//                    log.warn("未知的传感器ID: {}", deviceNo);
//                    continue;
//            }
//
//            // 设置共用的SAP位置信息（与PH处理方式类似）
//            properties.put("plant", "A7V0");
//            properties.put("mu", "MEC");
//            properties.put("area", "EXT");
//            properties.put("equipmentName", "EXTRL03");
//        }
//        return sendData;
//    }
//
//    private List<PropertyPostMessage> handleDataMix(List<PropertyPostMessage> sendData) {
//        for (PropertyPostMessage sendDatum : sendData) {
//            Map<String, Object> properties = sendDatum.getProperties();
//            properties.put("subPartName", "PH WATER SYSTEM NALCO");
//            properties.put("plant", "A7VO");
//            properties.put("mu", "MEC");
//            properties.put("area", "EXT");
//            properties.put("equipmentName", "EXTRU03");
//            properties.put("equipmentPartName", "COOLLINE");
//        }
//        return sendData;
//    }
//
//    //    private  List<PHData> generateMockPhData() {
////        List<PHData> mockData = new ArrayList<>();
////
////        // 添加5组模拟数据
////        mockData.add(new PHData("EXT3", 6.40599966, 6.394313812, "20250707_112230", p1, p2, p3, p4));
////        mockData.add(new PHData("EXT3", 6.394313112, 6.40597966, "20250707_112232", p1, p2, p3, p4));
////        mockData.add(new PHData("EXT3", 6.394311812, 6.40519966, "20250707_112233", p1, p2, p3, p4));
////        mockData.add(new PHData("EXT3", 6.394314812, 6.40599166, "20250707_112234", p1, p2, p3, p4));
////        mockData.add(new PHData("EXT3", 6.394513812, 6.40599946, "20250707_112235", p1, p2, p3, p4));
////
////        return mockData;
////    }
//    public static List<PropertyPostMessage> getSendDataEXT(Map<String, List<?>> stringListMap) {
//        List<PropertyPostMessage> data = new ArrayList<>();
//
//        // 1. 获取并检查数据
//        List<PHData> phDataList;
//
//        //phDataList = CSVParser.parseAllCSVInDirectory(directoryPath);
//        phDataList = (List<PHData>)stringListMap .get("EXT3");
//        if (phDataList.isEmpty()) {
//            log.warn("CSV解析结果为空");
//            return data;
//        }
//
//        // 2. 转换数据
//        for (PHData phData : phDataList) {
//            try {
//                // 处理PH值
//                data.add(createPropertyMessage(phData, "PH", 1, phData.getWater_ph1()));
//                data.add(createPropertyMessage(phData, "PH", 2, phData.getWater_ph2()));
//
//                // 处理压力值
//                data.add(createPressureMessage(phData, "TE", phData.getE1HeadPres()));
//                data.add(createPressureMessage(phData, "UME", phData.getE2HeadPres()));
//                data.add(createPressureMessage(phData, "LME", phData.getE3HeadPres()));
//                data.add(createPressureMessage(phData, "BE", phData.getE4HeadPres()));
//            } catch (Exception e) {
//                log.error("转换数据失败: {}", phData, e);
//            }
//        }
//
//        return data;
//    }
//
//    /**
//     * 创建PH属性消息对象
//     */
//    private static PropertyPostMessage createPropertyMessage(PHData phData, String metricType, int phNumber, Double value) {
//        String equipment = phData.getEquipment().trim();
//        char firstChar = equipment.charAt(0);
//        char lastChar = equipment.charAt(equipment.length() - 1);
//
//        // 生成设备编号
//        String deviceNo = String.format("P-%c-%c-PH-%d", firstChar, lastChar, phNumber);
//
//        // 创建属性映射
//        Map<String, Object> properties = new HashMap<>();
//        properties.put("metric", deviceNo);  // 使用设备编号作为metric
//        properties.put("value", value);
//
//        return buildCommonMessage(deviceNo, "PH", properties, phData);
//    }
//
//    /**
//     * 创建压力属性消息对象
//     */
//    private static PropertyPostMessage createPressureMessage(PHData phData, String pressureType, Double value) {
//        String deviceNo = String.format("P-E-3-%s-Pressure", pressureType);
//
//        // 创建属性映射
//        Map<String, Object> properties = new HashMap<>();
//        properties.put("metric", deviceNo);
//        properties.put("value", value);
//
//        return buildCommonMessage(deviceNo, "PRESSURE", properties, phData);
//    }
//
//    /**
//     * 构建通用消息部分
//     */
//    private static PropertyPostMessage buildCommonMessage(String deviceNo, String productNo,
//                                                          Map<String, Object> properties, PHData phData) {
//        // 创建并配置消息对象
//        PropertyPostMessage message = new PropertyPostMessage();
//        message.setDeviceNo(deviceNo);
//        message.setProductNo(productNo);
//        message.setProperties(properties);
//        message.setTenantId("2");
//        message.setType("MODEL_PROPERTY_POST");
//
//        // 日期处理
//        SimpleDateFormat csvFormat = new SimpleDateFormat("yyyyMMddHHmmss");
//        SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
//        isoFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
//
//        try {
//            String rawDateTime = phData.getDateTime().replace("_", "");
//            Date date = csvFormat.parse(rawDateTime);
//
//            properties.put("DateTime", isoFormat.format(date));
//            message.setTimestamp(date.getTime());
//        } catch (ParseException e) {
//            throw new RuntimeException("无效的日期格式: " + phData.getDateTime(), e);
//        }
//
//        return message;
//    }
//    private static PropertyPostMessage buildCommonMessageElc(String deviceNo, String productNo,
//                                                          Map<String, Object> properties, RtemData rtemData) {
//        // 创建并配置消息对象
//        PropertyPostMessage message = new PropertyPostMessage();
//        message.setDeviceNo(deviceNo);
//        message.setProductNo(productNo);
//        message.setProperties(properties);
//        message.setTenantId("2");
//        message.setType("MODEL_PROPERTY_POST");
//
//        // 日期处理
//        SimpleDateFormat csvFormat = new SimpleDateFormat("yyyy/M/d HH:mm:ss");
//        SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
//        isoFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
//
//        try {
//            String rawDateTime = rtemData.getTimestampUTC();
//            Date date = csvFormat.parse(rawDateTime);
//
//            properties.put("DateTime", isoFormat.format(date));
//            message.setTimestamp(date.getTime());
//        } catch (ParseException e) {
//            throw new RuntimeException("无效的日期格式: " + rtemData.getTimestampUTC(), e);
//        }
//
//        return message;
//    }
//    public static void main(String[] args) {
//        String directoryPath = "D:\\opt\\new\\ap-pdp-backend\\xiot-access\\src\\main\\resources";
//        Map<String, List<?>> stringListMap = null;
//        try {
//            stringListMap = UnifiedCsvParser.parseAllCSVInDirectory(directoryPath);
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//        List<PropertyPostMessage> propertyPostMessages = handleDataPress(getSendDataEXT(stringListMap));
//        for (PropertyPostMessage sendDatum : propertyPostMessages) {
//            String jsonMsg = JSONUtil.toJsonStr(sendDatum);
//            System.out.println("jsonMsg = " + jsonMsg);
//        }
//
//    }
//}
//
//
