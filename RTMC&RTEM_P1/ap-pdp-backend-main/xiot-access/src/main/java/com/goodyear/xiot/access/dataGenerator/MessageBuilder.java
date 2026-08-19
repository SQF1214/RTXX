package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.*;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.text.*;
import java.util.*;

public class MessageBuilder {
    public static PropertyPostMessage buildCommonMessage(
            String deviceNo, String productNo,
            Map<String, Object> properties, PHData phData) {

        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo(deviceNo);
        message.setProductNo(productNo);
        message.setProperties(properties);
        message.setTenantId("2");
        message.setType("MODEL_PROPERTY_POST");

        processTimestamp(message, properties, phData.getDateTime().replace("_", ""), "yyyyMMddHHmmss");
        return message;
    }
    public static PropertyPostMessage buildCommonSpeedExtMessage(
            String deviceNo, String productNo,
            Map<String, Object> properties, PHData phData) {

        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo(deviceNo);
        message.setProductNo(productNo);
        message.setProperties(properties);
        message.setTenantId("2");
        message.setType("MODEL_PROPERTY_POST");

        processTimestamp10(message, properties, phData.getDateTime().replace("_", ""), "yyyyMMddHHmmss");
        return message;
    }
    public static PropertyPostMessage buildCommonElectricityMessage(
            String deviceNo, String productNo,
            Map<String, Object> properties, RtemData rtemData) {

        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo(deviceNo);
        message.setProductNo(productNo);
        message.setProperties(properties);
        message.setTenantId("2");
        message.setType("MODEL_PROPERTY_POST");

        // 修复时间戳解析逻辑
        try {
            String timestamp = rtemData.getTimestampUTC(); // 假设是 "2025-07-30 18:45" (UTC)

            SimpleDateFormat[] possibleFormats = {
                    new SimpleDateFormat("yyyy-MM-dd HH:mm"),
                    new SimpleDateFormat("yyyy/M/d HH:mm:ss")
            };

            Date parsedDate = null;
            for (SimpleDateFormat format : possibleFormats) {
                format.setTimeZone(TimeZone.getTimeZone("UTC")); // <<--- 在这里也设置时区为UTC
                try {
                    parsedDate = format.parse(timestamp);
                    break;
                } catch (ParseException e) {
                    continue;
                }
            }

            if (parsedDate != null) {
                SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
                isoFormat.setTimeZone(TimeZone.getTimeZone("UTC")); // <<--- 格式化时也设置时区为UTC
                properties.put("DateTime", isoFormat.format(parsedDate));
                message.setTimestamp(parsedDate.getTime());
            } else {
                throw new ParseException("无法解析的时间格式: " + timestamp, 0);
            }
        } catch (Exception e) {
            throw new RuntimeException("处理时间戳失败: " + e.getMessage(), e);
        }
        return message;
    }
    private static void processTimestamp10(PropertyPostMessage message,
                                           Map<String, Object> properties,
                                           Object timestampValue,
                                           String pattern) {
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
            isoFormat.setTimeZone(TimeZone.getTimeZone("UTC"));

            Date date;

            if (timestampValue instanceof Long) {
                // 处理时间戳类型
                date = new Date((Long)timestampValue);
            } else if (timestampValue instanceof String) {
                // 处理字符串类型的日期
                String dateString = (String)timestampValue;

                if (pattern != null && !pattern.isEmpty()) {
                    // 如果有指定格式，按格式解析
                    SimpleDateFormat csvFormat = new SimpleDateFormat(pattern);
                    date = csvFormat.parse(dateString);
                } else if (dateString.matches("\\d+")) {
                    // 如果是纯数字字符串，当作时间戳处理
                    date = new Date(Long.parseLong(dateString));
                } else {
                    // 默认尝试ISO格式解析
                    date = isoFormat.parse(dateString);
                }
            } else {
                throw new IllegalArgumentException("不支持的timestampValue类型: " + timestampValue.getClass());
            }
              //  long tenSecondsAgoMillis = date.getTime() - 10000;
            long tenSecondsAgoMillis = date.getTime() - 5000;
            Date tenSecondsAgoDate = new Date(tenSecondsAgoMillis);
//            Date tenSecondsAgoDate = new Date(date.getTime());
            properties.put("DateTime", isoFormat.format(tenSecondsAgoDate));
            message.setTimestamp(tenSecondsAgoDate.getTime());
        } catch (ParseException | NumberFormatException e) {
            throw new RuntimeException("无效的时间戳格式: " + timestampValue, e);
        }
    }
    private static void processTimestamp(PropertyPostMessage message,
                                         Map<String, Object> properties,
                                         Object timestampValue,
                                         String pattern) {
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
            isoFormat.setTimeZone(TimeZone.getTimeZone("UTC"));

            Date date;

            if (timestampValue instanceof Long) {
                // 处理时间戳类型
                date = new Date((Long)timestampValue);
            } else if (timestampValue instanceof String) {
                // 处理字符串类型的日期
                String dateString = (String)timestampValue;

                if (pattern != null && !pattern.isEmpty()) {
                    // 如果有指定格式，按格式解析
                    SimpleDateFormat csvFormat = new SimpleDateFormat(pattern);
                    date = csvFormat.parse(dateString);
                } else if (dateString.matches("\\d+")) {
                    // 如果是纯数字字符串，当作时间戳处理
                    date = new Date(Long.parseLong(dateString));
                } else {
                    // 默认尝试ISO格式解析
                    date = isoFormat.parse(dateString);
                }
            } else {
                throw new IllegalArgumentException("不支持的timestampValue类型: " + timestampValue.getClass());
            }

            properties.put("DateTime", isoFormat.format(date));
            message.setTimestamp(date.getTime());
        } catch (ParseException | NumberFormatException e) {
            throw new RuntimeException("无效的时间戳格式: " + timestampValue, e);
        }
    }

    public static PropertyPostMessage buildCommonElectricityMSMessage(String deviceNo, String electricity, Map<String, Object> properties, ElcMsData elcMsData) {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo(deviceNo);
        message.setProductNo(electricity);
        message.setProperties(properties);
        message.setTenantId("2");
        message.setType("MODEL_PROPERTY_POST");

        processTimestampMs(message, properties, elcMsData.getTimestamp(), null);
        return message;
    }

    private static void processTimestampMs(PropertyPostMessage message,
                                           Map<String, Object> properties,
                                           Long timestampValue,
                                           String pattern) {
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
            // isoFormat.setTimeZone(TimeZone.getTimeZone("UTC"));

            Date date;
            date = new Date(timestampValue);
            properties.put("DateTime", isoFormat.format(date));
            message.setTimestamp(timestampValue);
        } catch (NumberFormatException e) {
            throw new RuntimeException("无效的时间戳格式: " + timestampValue, e);
        }
    }
    private static void processTimestampMsUtc(PropertyPostMessage message,
                                              Map<String, Object> properties,
                                              Long timestampValue,
                                              String pattern) {
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
            isoFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date;
            date = new Date(timestampValue);
            properties.put("DateTime", isoFormat.format(date));
            message.setTimestamp(timestampValue);
        } catch (NumberFormatException e) {
            throw new RuntimeException("无效的时间戳格式: " + timestampValue, e);
        }
    }
    public static PropertyPostMessage buildLine_in_prodMessage(String ext3LINEINPROD, Map<String, Object> properties, PHData phData) {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo(phData.getPcode());
        message.setProductNo(ext3LINEINPROD);
        message.setProperties(properties);
        message.setTenantId("2");
        message.setType("MODEL_PROPERTY_POST");
        processTimestampLineInProd(message, properties, phData.getDateTime().replace("_", ""), "yyyyMMddHHmmss");
        return message;
    }

    private static void processTimestampLineInProd(PropertyPostMessage message, Map<String, Object> properties, Object timestampValue, String pattern) {
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyyMMddHHmmss");
            Date date;
            if (timestampValue instanceof Long) {
                // 处理时间戳类型
                date = new Date((Long)timestampValue);
            } else if (timestampValue instanceof String) {
                // 处理字符串类型的日期
                String dateString = (String)timestampValue;

                if (pattern != null && !pattern.isEmpty()) {
                    // 如果有指定格式，按格式解析
                    SimpleDateFormat csvFormat = new SimpleDateFormat(pattern);
                    date = csvFormat.parse(dateString);
                } else if (dateString.matches("\\d+")) {
                    // 如果是纯数字字符串，当作时间戳处理
                    date = new Date(Long.parseLong(dateString));
                } else {
                    // 默认尝试ISO格式解析
                    date = isoFormat.parse(dateString);
                }
            } else {
                throw new IllegalArgumentException("不支持的timestampValue类型: " + timestampValue.getClass());
            }
            properties.put("DateTime", isoFormat.format(date));
            message.setTimestamp(date.getTime());
        } catch (ParseException | NumberFormatException e) {
            throw new RuntimeException("无效的时间戳格式: " + timestampValue, e);
        }
    }

    public static PropertyPostMessage buildCommonRtmcMessage(String deviceType, String prod, Map<String, Object> properties, ExtRtmcData rtemData) {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo(deviceType);
        message.setProductNo(prod);
        message.setProperties(properties);
        message.setTenantId("2");
        message.setType("MODEL_PROPERTY_POST");
        processRTMCTimestamp(message, properties, rtemData.getTimestamp(), "yyyy-MM-dd'T'HH:mm:ss");
        return message;
    }
    /**
     * 处理RTMCIoT平台的时间戳数据，将其转换为UTC时间并进行存储。
     * * @param message 消息对象，用于存储原始时间戳的毫秒数。
     * @param properties 属性映射，用于存储格式化后的UTC时间字符串。
     * @param timestampValue 待处理的时间戳值，可以是Long类型（毫秒数）或String类型。
     * @param pattern 如果timestampValue是String类型，可指定解析格式；如果为null或空，则使用默认规则。
     */
    public static void processRTMCTimestamp(PropertyPostMessage message,
                                            Map<String, Object> properties,
                                            Object timestampValue,
                                            String pattern) {
        try {
            // 定义一个用于输出UTC格式的格式化器
            SimpleDateFormat utcFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
            utcFormat.setTimeZone(TimeZone.getTimeZone("UTC"));

            Date date;

            if (timestampValue instanceof Long) {
                // 如果是毫秒数，直接创建Date对象。Date内部就是以UTC毫秒表示的。
                date = new Date((Long) timestampValue);
            } else if (timestampValue instanceof String) {
                String dateString = (String) timestampValue;
                SimpleDateFormat parser;

                if (pattern != null && !pattern.isEmpty()) {
                    // 如果提供了格式，按指定格式解析，并假设它是CST时间（中国标准时间）
                    parser = new SimpleDateFormat(pattern);
                    parser.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
                } else if (dateString.matches("\\d+")) {
                    // 如果是纯数字字符串，当作毫秒数处理
                    date = new Date(Long.parseLong(dateString));
                    properties.put("DateTime", utcFormat.format(date));
                    message.setTimestamp(date.getTime());
                    return; // 直接返回，避免重复处理
                } else {
                    // 默认尝试ISO格式解析，并假设其为CST时间
                    parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
                    parser.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
                }

                date = parser.parse(dateString);
            } else {
                throw new IllegalArgumentException("不支持的timestampValue类型: " + timestampValue.getClass());
            }

            // 将解析或转换后的Date对象格式化为UTC时间字符串，并存入properties
            properties.put("DateTime", utcFormat.format(date));
            // 将Date对象的毫秒数存入message对象，Date对象的getTime()方法返回的就是UTC毫秒数
            message.setTimestamp(date.getTime());
        } catch (ParseException | NumberFormatException e) {
            throw new RuntimeException("无效的时间戳格式: " + timestampValue, e);
        }
    }

    public static PropertyPostMessage buildPlcMessage(String deviceNo, String prodNo, Map<String, Object> properties, PlcData plcData) {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo(deviceNo);
        message.setProductNo(prodNo);
        message.setProperties(properties);
        message.setTenantId("2");
        message.setType("MODEL_PROPERTY_POST");

        processTimestampMsUtc(message, properties, plcData.getTimestamp(), null);
        return message;
    }

    public static PropertyPostMessage buildVIBMessage(String vibration, Map<String, Object> properties, VibData vibData) {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo(vibration);
        message.setProductNo(vibration);
        message.setProperties(properties);
        message.setTenantId("2");
        message.setType("MODEL_PROPERTY_POST");

        processTimestampVib(message, properties, vibData.getTime().replace("_", ""), null);
        return message;
    }

    private static void processTimestampVib(PropertyPostMessage message, Map<String, Object> properties, Object timestampValue, String pattern) {
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyyMMddHHmmss");
            Date date;
            if (timestampValue instanceof Long) {
                // 处理时间戳类型
                date = new Date((Long)timestampValue);
            } else if (timestampValue instanceof String) {
                // 处理字符串类型的日期
                String dateString = (String)timestampValue;

                if (pattern != null && !pattern.isEmpty()) {
                    // 如果有指定格式，按格式解析
                    SimpleDateFormat csvFormat = new SimpleDateFormat(pattern);
                    date = csvFormat.parse(dateString);
                } else if (dateString.matches("\\d{14}")) {  // 专门处理14位日期格式
                    date = isoFormat.parse(dateString);
                } else if (dateString.matches("\\d+")) {
                    // 如果是纯数字字符串，当作时间戳处理（只处理非14位的数字）
                    date = new Date(Long.parseLong(dateString));
                } else {
                    // 默认尝试ISO格式解析
                    date = isoFormat.parse(dateString);
                }
            } else {
                throw new IllegalArgumentException("不支持的timestampValue类型: " + timestampValue.getClass());
            }

            isoFormat.setTimeZone(TimeZone.getTimeZone("GMT+8"));
            properties.put("DateTime", isoFormat.format(date));
            message.setTimestamp(date.getTime());
        } catch (ParseException | NumberFormatException e) {
            throw new RuntimeException("无效的时间戳格式: " + timestampValue, e);
        }
    }
}