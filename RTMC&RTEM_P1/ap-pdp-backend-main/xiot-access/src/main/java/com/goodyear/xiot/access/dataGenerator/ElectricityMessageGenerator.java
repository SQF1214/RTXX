package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.*;

@Slf4j
public class ElectricityMessageGenerator {
    private static final String DEVICE_PREFIX = "P-M-4-Electricity-";

    public static List<PropertyPostMessage> createAllElectricityMessages(RtemData rtemData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.addAll(createThreePhaseDeviceMessages(rtemData, "TR401", "MIXING_CONTROLROOM4_4HV2_AB_CL_Elec"));
        messages.addAll(createTR402Messages(rtemData));
        messages.addAll(createThreePhaseDeviceMessages(rtemData, "TR404", "AB_PM1000"));
        messages.addAll(createThreePhaseDeviceMessages(rtemData, "TR405", "AB_PM1000"));
        List<PropertyPostMessage> propertyPostMessages = DataProcessor.handleDataMix(messages);
        return propertyPostMessages;
    }

    private static List<PropertyPostMessage> createThreePhaseDeviceMessages(
            RtemData rtemData, String deviceType, String fieldPrefix) {

        List<PropertyPostMessage> messages = new ArrayList<>();
        String deviceNo = DEVICE_PREFIX + deviceType;

        try {
            // 动态构建方法名（兼容TR401的特殊前缀）
            String baseMethodName = "getPul_" + deviceType + "_" + fieldPrefix;

            Method getV1 = rtemData.getClass().getMethod(baseMethodName + "_V1");
            Method getV2 = rtemData.getClass().getMethod(baseMethodName + "_V2");
            Method getV3 = rtemData.getClass().getMethod(baseMethodName + "_V3");
            Method getI1 = rtemData.getClass().getMethod(baseMethodName + "_I1");
            Method getI2 = rtemData.getClass().getMethod(baseMethodName + "_I2");
            Method getI3 = rtemData.getClass().getMethod(baseMethodName + "_I3");
            Method getKwh = rtemData.getClass().getMethod(baseMethodName + "_kWh");

            // 处理可能的空值
            String v1 = Optional.ofNullable((String) getV1.invoke(rtemData)).orElse("0");
            String v2 = Optional.ofNullable((String) getV2.invoke(rtemData)).orElse("0");
            String v3 = Optional.ofNullable((String) getV3.invoke(rtemData)).orElse("0");
            String i1 = Optional.ofNullable((String) getI1.invoke(rtemData)).orElse("0");
            String i2 = Optional.ofNullable((String) getI2.invoke(rtemData)).orElse("0");
            String i3 = Optional.ofNullable((String) getI3.invoke(rtemData)).orElse("0");
            String kwh = Optional.ofNullable((String) getKwh.invoke(rtemData)).orElse("0");

            // 生成消息（保持原有逻辑）
            messages.add(createSingleMetricMessage(deviceNo, "V1", v1, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "V2", v2, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "V3", v3, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "I1", i1, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "I2", i2, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "I3", i3, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "KWH", kwh, rtemData));
        } catch (Exception e) {
            System.err.println("为设备" + deviceType + "创建消息时出错: " + e.getMessage());
            log.error(e.toString());
            
        }
        return messages;
    }

    private static List<PropertyPostMessage> createTR402Messages(RtemData rtemData) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        String deviceNo = DEVICE_PREFIX + "TR402";

        try {
            String e6 = rtemData.getPul_TR402_AB_PM3000_kWh_E6();
            String e3 = rtemData.getPul_TR402_AB_PM3000_kWh_E3();
            String e0 = rtemData.getPul_TR402_AB_PM3000_kWh_E0();

//            String formattedE6 = (e6 != null) ? String.format("%03d", Integer.parseInt(e6)) : "000";
//            String formattedE3 = (e3 != null) ? String.format("%03d", Integer.parseInt(e3)) : "000";
//            String formattedE0 = (e0 != null) ? String.format("%03d", Integer.parseInt(e0)) : "000";
            String formattedE6 = (e6 != null) ? String.format("%03d", new BigDecimal(e6).intValue()) : "000";
            String formattedE3 = (e3 != null) ? String.format("%03d", new BigDecimal(e3).intValue()) : "000";
            String formattedE0 = (e0 != null) ? String.format("%03d", new BigDecimal(e0).intValue()) : "000";
            String combinedKwh = formattedE6 + formattedE3 + formattedE0;

            messages.add(createSingleMetricMessage(deviceNo, "KWH", combinedKwh, rtemData));

            String baseMethodName = "getPul_" + "TR402" + "_" + "AB_PM3000";
            Method getV1 = rtemData.getClass().getMethod(baseMethodName + "_V1");
            Method getV2 = rtemData.getClass().getMethod(baseMethodName + "_V2");
            Method getV3 = rtemData.getClass().getMethod(baseMethodName + "_V3");
            Method getI1 = rtemData.getClass().getMethod(baseMethodName + "_I1");
            Method getI2 = rtemData.getClass().getMethod(baseMethodName + "_I2");
            Method getI3 = rtemData.getClass().getMethod(baseMethodName + "_I3");
            String v1 = Optional.ofNullable((String) getV1.invoke(rtemData)).orElse("0");
            String v2 = Optional.ofNullable((String) getV2.invoke(rtemData)).orElse("0");
            String v3 = Optional.ofNullable((String) getV3.invoke(rtemData)).orElse("0");
            String i1 = Optional.ofNullable((String) getI1.invoke(rtemData)).orElse("0");
            String i2 = Optional.ofNullable((String) getI2.invoke(rtemData)).orElse("0");
            String i3 = Optional.ofNullable((String) getI3.invoke(rtemData)).orElse("0");
            messages.add(createSingleMetricMessage(deviceNo, "V1", v1, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "V2", v2, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "V3", v3, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "I1", i1, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "I2", i2, rtemData));
            messages.add(createSingleMetricMessage(deviceNo, "I3", i3, rtemData));

        } catch (Exception e) {
            System.err.println("为TR402创建消息时出错: " + e.getMessage());
        }

        return messages;
    }

    private static PropertyPostMessage createSingleMetricMessage(
            String deviceNo, String metricSuffix, String value, RtemData rtemData) {

        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceNo + "-" + metricSuffix);
        properties.put("value", parseNumber(value));

        return MessageBuilder.buildCommonElectricityMessage(deviceNo, "Electricity", properties, rtemData);
    }
    public static Number parseNumber(String str) {
        // Handle null or empty string
        if (str == null || str.trim().isEmpty()) {
            return null;
        }
        
        try {
            // 先尝试解析为整数
            return Integer.parseInt(str);
        } catch (NumberFormatException e1) {
            try {
                // 如果失败，尝试解析为小数
                return Double.parseDouble(str);
            } catch (NumberFormatException e2) {
                return null; // 不是有效数字
            }
        }
    }
}