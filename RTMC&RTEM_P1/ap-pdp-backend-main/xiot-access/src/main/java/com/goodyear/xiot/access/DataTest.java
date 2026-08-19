package com.goodyear.xiot.access;

import com.goodyear.xiot.access.csv.UnifiedCsvParser;
import com.goodyear.xiot.access.dataGenerator.Elec1000MsMessageGenerator;
import com.goodyear.xiot.access.dataGenerator.ElectricityMessageGenerator;
import com.goodyear.xiot.access.dataGenerator.PhMessageGenerator;
import com.goodyear.xiot.access.dataGenerator.PressureMessageGenerator;
import com.goodyear.xiot.access.dto.ElcMsData;
import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.Channels;
import com.goodyear.xiot.access.kafka.KafkaBatchSender;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import com.goodyear.xiot.access.dataGenerator.*;
import com.goodyear.xiot.access.dto.*;
import com.goodyear.xiot.access.kafka.*;
import io.lettuce.core.RedisCommandTimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.File;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 异步API调用处理器，负责处理压力/PH数据、电力数据和秒级电力数据
 */
@Component
@Slf4j
public class DataTest {
    // 数据目录配置（Windows开发环境路径）
//    public static final String PRESSURE_PH_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\p";
//    public static final String ELECTRICITY_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\e";
//    public static final String ELECTRICITY_MS_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\ems";

    // 生产环境路径（已注释）
    @Value("${file.paths.pressure-ph-dir}")
    private String PRESSURE_PH_DIR;

    @Value("${file.paths.electricity-dir}")
    private String ELECTRICITY_DIR;

    @Value("${file.paths.electricity-ms-dir}")
    private String ELECTRICITY_MS_DIR;

    //    public static final String PRESSURE_PH_DIR = "/main/backend-frontend/xiot-access/goodyedata/ext3_iot/";
//    public static final String ELECTRICITY_DIR = "/main/backend-frontend/xiot-access/goodyedata/mix4_rtem15min/";
//    public static final String ELECTRICITY_MS_DIR = "/main/backend-frontend/xiot-access/goodyedata/mixer-cnp/";
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Resource
    private PHDataUpdater phDataUpdater;


    public DataTest(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * 主处理方法，依次处理各类数据
     */
    public void postPropertyData() {
        try {
            log.info("开始处理属性数据...");
            List<PropertyPostMessage> messages = new ArrayList<>();
            // 处理压力和PH数据
            //   List<PropertyPostMessage> phData = processPressureAndPhData();
            //     List<PropertyPostMessage> electricityData = processElectricityData();// 处理普通电力数据
            List<PropertyPostMessage> propertyPostMessages = processElectricityData1000Ms();
            //  System.out.println("propertyPostMessages.size() = " + propertyPostMessages.size());
            // processElectricityData1000Ms(); // 处理秒级电力数据
            //  messages.addAll(phData);
            //    messages.addAll(electricityData);
            messages.addAll(propertyPostMessages);
            sendToKafka(messages,"");
            log.info("属性数据处理完成");
        } catch (Exception e) {
            log.error("处理数据失败", e);
            throw new RuntimeException("处理数据失败", e);
        }
    }

    // ====================== 压力与PH数据处理 ======================

    /**
     * 处理压力与PH数据（优化后的并行版本）
     */
    private  List<PropertyPostMessage>  processElectricityData1000Ms() throws Exception {
        List<PropertyPostMessage> messages = processSingleFile(ELECTRICITY_MS_DIR, "ELCM");
        log.info("电力秒级数据处理完成: {}", messages.size());
        return messages;

    }
    private  List<PropertyPostMessage> processElectricityData() throws Exception {
        // 1. 获取待处理文件
        List<PropertyPostMessage> messages = processSingleFile(ELECTRICITY_DIR, "RTEM");
        log.info("电力数据处理完成: {}", messages.size());
        //  sendToKafka(messages,"RTEM");
        return messages;
    }
    private      List<PropertyPostMessage> processPressureAndPhData() throws Exception {
        List<PropertyPostMessage> messages = processSingleFile(PRESSURE_PH_DIR, "EXT3");
        log.info("压力与PH数据处理完成: {}", messages.size());
        // sendToKafka(messages,"EXT3");
        return messages;
    }
    private Collection<? extends PropertyPostMessage> processEmixData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        // 处理EMIX数据（电力）
        List<RtemData> rtemDataList = (List<RtemData>) data.get("RTEM");
        if (rtemDataList != null) {
            rtemDataList.forEach(rtemData ->
                    messages.addAll(ElectricityMessageGenerator.createAllElectricityMessages(rtemData)));
        }

        return messages;
    }


    private Collection<? extends PropertyPostMessage> processELCData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        // 处理EXT数据（PH和压力）
        List<ElcMsData> elcMsDataList = (List<ElcMsData>) data.get("ELCM");
        if (elcMsDataList != null) {
            elcMsDataList.forEach(elcMsData -> {
                messages.addAll(Elec1000MsMessageGenerator.createMessages(elcMsData));
            });
        }
        return messages;

    }



    // ====================== 辅助方法 ======================



    /**
     * 过滤出需要处理的文件
     */
    private List<File> filterProcessableFiles(File[] files) {
        Map<String, Boolean> processStatus = phDataUpdater.shouldProcessFilesBatch(
                Arrays.stream(files)
                        .map(File::getAbsolutePath)
                        .collect(Collectors.toList())
        );

        return Arrays.stream(files)
                .filter(file -> processStatus.get(file.getAbsolutePath()))
                .collect(Collectors.toList());
    }


    // 辅助方法：动态调整批次大小
    private int adjustBatchSize(List<File> batch, int currentSize, int min, int max) {
        long avgFileSize = batch.stream().mapToLong(File::length).sum() / batch.size();
        if (avgFileSize > 10 * 1024 * 1024) { // 文件大于10MB时减少批次
            return Math.max(min, currentSize / 2);
        }
        return Math.min(max, currentSize);
    }

    // 辅助方法：从文件名提取最新时间戳
    private String updateLatestTimestamp(List<String> filePaths, String currentLatest) {
        return filePaths.stream()
                .map(path -> {
                    Matcher m = Pattern.compile(".*_(\\d{8})_(\\d{6})\\.csv$")
                            .matcher(new File(path).getName());
                    return m.matches() ? m.group(1) + m.group(2) : null;
                })
                .filter(Objects::nonNull)
                .max(String::compareTo)
                .orElse(currentLatest);
    }

    // 辅助方法：发送Kafka并更新Redis
    private void flushKafkaAndRedis(List<PropertyPostMessage> messages,
                                    String latestTimestamp,
                                    String dataType) {
        try {
            // 1. 发送Kafka


            // 2. 更新Redis时间戳

        } catch (Exception e) {
            log.error("Kafka/Redis操作失败", e);
            // 可加入重试逻辑
        }
    }
    /**
     * 从文件名解析时间戳（线程安全）
     * @param file 待处理文件
     * @return 标准化时间戳（格式：yyyyMMddHHmmss），解析失败返回null
     */
    public String parseTimestampFromFile(File file) {
        // 两种格式的正则表达式
        final Pattern PATTERN = Pattern.compile(
                ".*_(\\d{4})(\\d{2})(\\d{2})_(\\d{2})(\\d{2})(\\d{2})\\.csv$|" +  // 格式1：yyyyMMdd_HHmmss
                        ".*_(\\d{4})-(\\d{2})-(\\d{2})-(\\d{2})-(\\d{2})-(\\d{2})\\.csv$" // 格式2：yyyy-MM-dd-HH-mm-ss
        );

        Matcher matcher = PATTERN.matcher(file.getName());
        if (!matcher.matches()) {
            return null;
        }

        try {
            // 处理格式1：yyyyMMdd_HHmmss（捕获组1-6）
            if (matcher.group(1) != null) {
                String yyyyMMdd = matcher.group(1) + matcher.group(2) + matcher.group(3);
                String HHmmss = matcher.group(4) + matcher.group(5) + matcher.group(6);
                return validateTimestamp(yyyyMMdd + HHmmss);
            }
            // 处理格式2：yyyy-MM-dd-HH-mm-ss（捕获组7-12）
            else {
                String yyyyMMdd = matcher.group(7) + matcher.group(8) + matcher.group(9);
                String HHmmss = matcher.group(10) + matcher.group(11) + matcher.group(12);
                return validateTimestamp(yyyyMMdd + HHmmss);
            }
        } catch (Exception e) {
            log.warn("文件名时间戳解析失败：{}", file.getName(), e);
            return null;
        }
    }

    /**
     * 校验时间戳有效性（防止非法日期如20231301）
     */
    private String validateTimestamp(String timestamp) {
        if (timestamp.length() != 14) return null;

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
            sdf.setLenient(false); // 严格模式
            sdf.parse(timestamp);  // 尝试解析
            return timestamp;      // 有效则返回
        } catch (ParseException e) {
            log.debug("无效时间戳：{}", timestamp);
            return null;
        }
    }


    /**
     * 处理单个文件
     */
    private List<PropertyPostMessage> processSingleFile(String path, String type) throws Exception {
        String filename = type;
        log.debug("开始处理文件: {}", filename);
        List<PropertyPostMessage> messages = new ArrayList<>();
        switch (type) {
            case "RTEM":
                messages = withRedisRetry(() -> {
                    Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(
                            path);
                    return (List<PropertyPostMessage>) processEmixData(data);
                });
                break;
            case "EXT3":
                messages = withRedisRetry(() -> {
                    Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(
                            path);
                    return (List<PropertyPostMessage>) processExtData(data);
                });
                break;
            case "ELCM":
                messages = withRedisRetry(() -> {
                    Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(
                            path);
                    return (List<PropertyPostMessage>) processELCData(data);
                });
                break;
        }
        log.debug("文件处理完成: {}", filename);
        return messages;
    }

    /**
     * 标记文件为已处理（带重试机制）
     */
    private void markFilesAsProcessed(List<String> processedFiles) {
        try {
            withRedisRetry(() -> {
                phDataUpdater.markFilesAsProcessedBatch(processedFiles);
                return null;
            });
        } catch (Exception e) {
            log.error("批量标记文件为已处理失败", e);
        }
    }

    /**
     * 发送消息到Kafka
     */
    private void sendToKafka(List<PropertyPostMessage> messages, String dataType) {
        new KafkaBatchSender(kafkaTemplate, Channels.PROPERTY_POST_CHANNEL)
                .sendBatchHighPerformance(messages);
        log.info("已发送 {} 条{}消息到Kafka", messages.size(), dataType);
    }

    // ====================== 数据处理方法 ======================

    /**
     * 处理EXT数据（PH和压力）
     */
    private Collection<? extends PropertyPostMessage> processExtData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        List<PHData> phDataList = (List<PHData>) data.get("EXT3");
        if (phDataList != null) {
            phDataList.forEach(phData -> {
                messages.addAll(PhMessageGenerator.createPhMessages(phData));
                messages.addAll(PressureMessageGenerator.createPressureMessages(phData));
            });
        }
        return messages;
    }



    // ====================== 工具方法 ======================

    /**
     * 计算最优线程数
     */
    private int calculateOptimalThreadCount(int fileCount) {
        int availableProcessors = Runtime.getRuntime().availableProcessors();
        return Math.min(Math.max(4, fileCount / 50), availableProcessors * 2);
    }

    /**
     * 列表分片
     */
    private <T> List<List<T>> partitionList(List<T> list, int size) {
        List<List<T>> partitions = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            partitions.add(list.subList(i, Math.min(i + size, list.size())));
        }
        return partitions;
    }

    /**
     * Redis操作重试机制
     */
    private <T> T withRedisRetry(Callable<T> action) throws Exception {
        int maxRetries = 3;
        int retryDelayMs = 1000;
        Exception lastException = null;

        for (int i = 0; i < maxRetries; i++) {
            try {
                return action.call();
            } catch (RedisCommandTimeoutException | RedisConnectionFailureException e) {
                lastException = e;
                log.warn("Redis操作超时，尝试第 {} 次重试...", i + 1);
                if (i < maxRetries - 1) {
                    Thread.sleep(retryDelayMs * (i + 1)); // NOSONAR
                }
            }
        }
        throw lastException;
    }

    /**
     * 进度跟踪器
     */
    private static class ProgressTracker {
        private final int total;
        private final long startTime;
        private final AtomicInteger processed = new AtomicInteger();
        private final AtomicInteger successes = new AtomicInteger();
        private final AtomicInteger failures = new AtomicInteger();

        ProgressTracker(int total) {
            this.total = total;
            this.startTime = System.currentTimeMillis();
        }

        void recordSuccess() {
            successes.incrementAndGet();
        }

        void recordFailure() {
            failures.incrementAndGet();
        }

        void updateProgress() {
            int current = processed.incrementAndGet();
            if (current % 10 == 0 || current == total) {
                printProgress(current);
            }
        }

        private void printProgress(int current) {
            long elapsedSec = (System.currentTimeMillis() - startTime) / 1000;
            double progress = current * 100.0 / total;
            double speed = Math.max(0.001, current / (double)Math.max(1, elapsedSec)); // 最小速度 0.001/s
            long eta = (long) ((total - current) / speed);

            log.info("进度: {}/{} ({}%) | 速度: {}/s | 耗时: {}s | ETA: {}s | 成功: {} 失败: {}",
                    current, total, String.format("%.1f", progress),
                    String.format("%.1f", speed), elapsedSec, eta,
                    successes.get(), failures.get());
        }

        String getSummary() {
            long elapsedSec = (System.currentTimeMillis() - startTime) / 1000;
            return String.format("总数=%d, 成功=%d, 失败=%d, 总耗时=%ds",
                    total, successes.get(), failures.get(), elapsedSec);
        }
    }
}