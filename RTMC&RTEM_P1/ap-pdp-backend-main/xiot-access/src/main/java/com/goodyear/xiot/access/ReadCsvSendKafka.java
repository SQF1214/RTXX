package com.goodyear.xiot.access;

import com.goodyear.xiot.access.csv.S3Service;
import com.goodyear.xiot.access.csv.UnifiedCsvParser;
import com.goodyear.xiot.access.dataGenerator.*;
import com.goodyear.xiot.access.dto.*;
import com.goodyear.xiot.access.kafka.Channels;
import com.goodyear.xiot.access.kafka.KafkaBatchSender;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import com.goodyear.xiot.access.dataGenerator.*;

import io.lettuce.core.RedisCommandTimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 异步API调用处理器，负责处理压力/PH数据、电力数据和秒级电力数据
 */
@Component
@Slf4j
public class ReadCsvSendKafka {
    // S3路径配置
    @Value("${s3.paths.pressure-ph-prefix}")
    private String S3_PRESSURE_PH_PREFIX;

    @Value("${s3.paths.electricity-prefix}")
    private String S3_ELECTRICITY_PREFIX;

    @Value("${s3.paths.electricity-ms-prefix}")
    private String S3_ELECTRICITY_MS_PREFIX;

    @Value("${s3.paths.ext3-iot-rtmc}")
    private String S3_EXT_RTMC_PREFIX;
    @Value("${s3.paths.ext3-iot-vibration}")
    private String S3_EXT_VIB_PREFIX;
    @Value("${s3.paths.batchoff-prefix}")
    private String S3_PLC_PREFIX;
//  /sync-global/ext3_iot/
//            /sync-global/mix4_rtem15min/
//     /sync-global/mixer-cnp/
//    private final String S3_PRESSURE_PH_PREFIX = "dev/ext3_iot/";
//    private final String S3_ELECTRICITY_PREFIX = "dev/mix4_rtem15min/";
//    private final String S3_ELECTRICITY_MS_PREFIX = "dev/mixer-cnp/";

    // 本地文件路径配置
    @Value("${file.paths.pressure-ph-dir}")
    private String LOCAL_PRESSURE_PH_DIR;

    @Value("${file.paths.electricity-dir}")
    private String LOCAL_ELECTRICITY_DIR;

    @Value("${file.paths.electricity-ms-dir}")
    private String LOCAL_ELECTRICITY_MS_DIR;

    @Value("${file.paths.ext-iot-rtmc}")
    private String LOCAL_RTMC_DIR;

    @Value("${file.paths.ext-iot-vibration}")
    private String LOCAL_VIB_DIR;
    @Value("${file.paths.batchoff-dir}")
    private String LOCAL_PLC_DIR;
    // 控制标志：用于切换S3 true 和本地文件读取
    //@Value("${app.read-from-s3:true}")
   // private boolean readFromS3 = false; // 假设此值从配置中读取，或者您手动设置
    private boolean readFromS3 = true; // 假设此值从配置中读取，或者您手动设置
    // 假设 sourcePath 是 "sync-global/ext3_iot/" 或类似路径，
    // 并且我们希望将顶层文件夹 "sync-global/" 替换为 "processed/"
    @Value("${s3.paths.sourcePrefix}")
    String sourcePrefix;
    String processedPrefix = "processed/";
    @Autowired // NOSONAR
    private S3Service s3Service;

    private final KafkaTemplate<String, String> kafkaTemplate;
    @Resource
    private PHDataUpdater phDataUpdater;

    // ExecutorService for parallel processing
    private ExecutorService executorService;
    private final int MAX_RETRIES = 3;
    private final long RETRY_DELAY_MS = 1000;

    public ReadCsvSendKafka(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @javax.annotation.PostConstruct
    public void init() {
        // 创建一个固定大小的线程池，例如根据CPU核心数
        int corePoolSize = Runtime.getRuntime().availableProcessors();
        executorService = Executors.newFixedThreadPool(corePoolSize);
    }

    // Time pattern for parsing timestamps from filenames/S3 keys
    private static final Pattern PATTERN = Pattern.compile(
            ".*_(\\d{4})(\\d{2})(\\d{2})_(\\d{2})(\\d{2})(\\d{2})(?:\\.csv)?$|" + // Example: _YYYYMMDD_HHMMSS.csv
                    ".*_(\\d{4})-(\\d{2})-(\\d{2})-(\\d{2})-(\\d{2})-(\\d{2})(?:\\.csv)?$|" + // Example: _YYYY-MM-DD-HH-MM-SS.csv
                    "^pul_mixer-plc-1000ms-CNP04_(\\d{4})-(\\d{2})-(\\d{2})-(\\d{2})-(\\d{2})-(\\d{2})(?:\\.csv)?$" // Example: pul_mixer-plc-1000ms-CNP04_YYYY-MM-DD-HH-MM-SS.csv
    );


    /**
     * 内部类，用于封装 processFiles 方法的返回结果
     * 包含处理后的消息列表、创建的临时目录路径以及当前批次中最新文件的时间戳
     */
    public static class ProcessingResult {
        public List<PropertyPostMessage> messages;
        public Path tempDir;
        public String latestTimestampInBatch; // 新增：当前批次中最新文件的时间戳

        public ProcessingResult(List<PropertyPostMessage> messages, Path tempDir, String latestTimestampInBatch) {
            this.messages = messages;
            this.tempDir = tempDir;
            this.latestTimestampInBatch = latestTimestampInBatch;
        }
    }

    /**
     * 主处理方法，依次处理各类数据
     */
    public void postExt3PropertyDataBatchNew() {
        log.info("处理EXT3数据任务开始 {}", LocalDateTime.now());
        try {
            String sourcePath = readFromS3 ? S3_PRESSURE_PH_PREFIX : LOCAL_PRESSURE_PH_DIR;

            // 调用通用的分批处理方法，传入 EXT3 相关的参数
            processDataInBatches(sourcePath, "EXT3",
                    // 这里传入一个 Lambda 表达式，用于执行解析操作
                    (dirPath) -> {
                        try {
                            return UnifiedCsvParser.parseAllCSVInDirectory(dirPath);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    },
                    // 这里传入一个方法引用，用于生成消息
                    this::processExtData);

        } catch (Exception e) {
            log.error("处理EXT3数据任务整体失败: {}", e.getMessage(), e);
        } finally {
            log.info("处理EXT3数据任务结束 {}", LocalDateTime.now());
        }
    }

    public void postExtVIB() {
        log.info("处理VIBRATION数据任务开始 {}", LocalDateTime.now());
        try {
            String sourcePath = readFromS3 ? S3_EXT_VIB_PREFIX : LOCAL_VIB_DIR;

            // 调用通用的分批处理方法，传入 RTMC 相关的参数
            processDataInBatches(sourcePath, "VIBRATION",
                    // 这里传入一个 Lambda 表达式，用于执行解析操作
                    (dirPath) -> {
                        try {
                            return UnifiedCsvParser.parseAllCSVInDirectory(dirPath);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    },
                    // 这里传入一个方法引用，用于生成消息
                    this::processVIBRATIONData);

        } catch (Exception e) {
            log.error("处理VIBRATION数据任务整体失败: {}", e.getMessage(), e);
        } finally {
            log.info("处理VIBRATION数据任务结束 {}", LocalDateTime.now());
        }
    }

    public void postExtRTMC() {
        log.info("处理RTMC数据任务开始 {}", LocalDateTime.now());
        try {
            String sourcePath = readFromS3 ? S3_EXT_RTMC_PREFIX : LOCAL_RTMC_DIR;

            // 调用通用的分批处理方法，传入 RTMC 相关的参数
            processDataInBatches(sourcePath, "RTMC",
                    // 这里传入一个 Lambda 表达式，用于执行解析操作
                    (dirPath) -> {
                        try {
                            return UnifiedCsvParser.parseAllCSVInDirectory(dirPath);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    },
                    // 这里传入一个方法引用，用于生成消息
                    this::processRTMCData);

        } catch (Exception e) {
            log.error("处理RTMC数据任务整体失败: {}", e.getMessage(), e);
        } finally {
            log.info("处理RTMC数据任务结束 {}", LocalDateTime.now());
        }
    }

    public void postPlc() {
        log.info("处理batchoff数据任务开始 {}", LocalDateTime.now());
        try {
            String sourcePath = readFromS3 ? S3_PLC_PREFIX : LOCAL_PLC_DIR;

            // 调用通用的分批处理方法，传入 RTMC 相关的参数
            processDataInBatches(sourcePath, "PLC",
                    // 这里传入一个 Lambda 表达式，用于执行解析操作
                    (dirPath) -> {
                        try {
                            return UnifiedCsvParser.parseAllCSVInDirectory(dirPath);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    },
                    // 这里传入一个方法引用，用于生成消息
                    this::processPLCData);

        } catch (Exception e) {
            log.error("处理batchoff数据任务整体失败: {}", e.getMessage(), e);
        } finally {
            log.info("处理batchoff数据任务结束 {}", LocalDateTime.now());
        }
    }


    public void postElcmPropertyDataBatch() {
        log.info("处理ELCM数据任务开始 {}", LocalDateTime.now());
        try {
            String sourcePath = readFromS3 ? S3_ELECTRICITY_MS_PREFIX : LOCAL_ELECTRICITY_MS_DIR;
            processDataInBatches(sourcePath, "ELCM",
                    (dirPath) -> {
                        try {
                            return UnifiedCsvParser.parseAllCSVInDirectory(dirPath);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    },
                    this::processELCData);
        } catch (Exception e) {
            log.error("处理ELCM数据任务整体失败: {}", e.getMessage(), e);
        } finally {
            log.info("处理ELCM数据任务结束 {}", LocalDateTime.now());
        }
    }

    public void postRtemPropertyDataBatch() {
        log.info("处理RTEM数据任务开始 {}", LocalDateTime.now());
        try {
            String sourcePath = readFromS3 ? S3_ELECTRICITY_PREFIX : LOCAL_ELECTRICITY_DIR;
            processDataInBatches(sourcePath, "RTEM",
                    (dirPath) -> {
                        try {
                            return UnifiedCsvParser.parseAllCSVInDirectory(dirPath);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    },
                    this::processEmixData);
        } catch (Exception e) {
            log.error("处理RTEM数据任务整体失败: {}", e.getMessage(), e);
        } finally {
            log.info("处理RTEM数据任务结束 {}", LocalDateTime.now());
        }
    }

    /**
     * 通用的分批处理方法，模仿EXT3的逻辑。
     *
     * @param sourcePath               S3前缀或本地目录。
     * @param type                     文件类型 ("RTEM", "ELCM")。
     * @param parserFunction           根据类型解析数据的方法。
     * @param messageGeneratorFunction 根据解析结果生成消息的方法。
     * @throws Exception
     */
    private void processDataInBatches(String sourcePath, String type, Function<String, Map<String, List<?>>> parserFunction, Function<Map<String, List<?>>, List<PropertyPostMessage>> messageGeneratorFunction) throws Exception {
        List<String> s3ObjectKeys = new ArrayList<>();
        List<Path> allFilesToProcess = new ArrayList<>();

        // 1. 获取上次处理的时间戳
        String lastProcessedTimestamp = withRedisRetry(() -> phDataUpdater.getLatestTimestamp(type));
        log.debug("上次处理的 {} 类型时间戳: {}", type, lastProcessedTimestamp != null ? lastProcessedTimestamp : "无");

        // 2. 获取所有待处理的文件/S3对象列表
        if (readFromS3) {
            s3ObjectKeys = s3Service.listObjects(sourcePath).stream()
                    .filter(key -> {
                        String timestamp = parseTimestampFromS3Key(key);
                        return timestamp != null && (lastProcessedTimestamp == null || timestamp.compareTo(lastProcessedTimestamp) > 0);
                    })
                    .sorted(Comparator.comparing(this::parseTimestampFromS3Key))
                    .collect(Collectors.toList());
        } else {
            Path localDirPath = Paths.get(sourcePath);
            try (Stream<Path> stream = Files.list(localDirPath)) {
                allFilesToProcess = stream.filter(path -> {
                            String filename = path.getFileName().toString();
                            String timestamp = parseTimestampFromString(filename);
                            return filename.endsWith(".csv") && Files.isRegularFile(path) &&
                                    (timestamp != null && (lastProcessedTimestamp == null || timestamp.compareTo(lastProcessedTimestamp) > 0));
                        })
                        .sorted(Comparator.comparing(path -> parseTimestampFromString(path.getFileName().toString())))
                        .collect(Collectors.toList());
            }
        }

        if ((readFromS3 && s3ObjectKeys.isEmpty()) || (!readFromS3 && allFilesToProcess.isEmpty())) {
            log.info("在源 '{}' 下没有找到新的 {} 类型文件需要处理。", sourcePath, type);
            return;
        }

        log.info("类型 '{}' 待处理文件总数: {}", type, readFromS3 ? s3ObjectKeys.size() : allFilesToProcess.size());

        int totalFiles = readFromS3 ? s3ObjectKeys.size() : allFilesToProcess.size();
        int batchSize = 1000; // 批次大小可以配置
        for (int i = 0; i < totalFiles; i += batchSize) {
            List<String> s3KeysBatch = readFromS3 ? s3ObjectKeys.subList(i, Math.min(i + batchSize, totalFiles)) : null;
            List<Path> filesBatch = !readFromS3 ? allFilesToProcess.subList(i, Math.min(i + batchSize, totalFiles)) : null;

            Path tempDir = null;
            String latestTimestampInBatch = null;

            try {
                tempDir = Files.createTempDirectory(type.toLowerCase() + "-batch-process-" + i + "-");// NOSONAR
                log.debug("为批次 {} 创建临时目录: {}", i, tempDir.toAbsolutePath());

                if (readFromS3) {
                    for (String key : s3KeysBatch) {
                        String fileName = key.substring(key.lastIndexOf('/') + 1);
                        Path tempFilePath = tempDir.resolve(fileName);
                        s3Service.downloadFileToPath(key, tempFilePath);
                        latestTimestampInBatch = parseTimestampFromS3Key(key);
                    }
                } else {
                    for (Path file : filesBatch) {
                        Path tempFilePath = tempDir.resolve(file.getFileName());
                        Files.copy(file, tempFilePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        latestTimestampInBatch = parseTimestampFromString(file.getFileName().toString());
                    }
                }

                // 核心: 使用传入的函数解析数据
                Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(tempDir.toString());
                List<PropertyPostMessage> messages = messageGeneratorFunction.apply(data);

                if (!messages.isEmpty()) {
                    sendToKafka(messages, type);

                    if (latestTimestampInBatch != null) {
                        String finalLatestTimestampInBatch = latestTimestampInBatch;
                        withRedisRetry(() -> {
                            phDataUpdater.updateLatestTimestamp(type, finalLatestTimestampInBatch);
                            return null;
                        });
                        log.info("更新 {} 最新时间戳到Redis: {}", type, latestTimestampInBatch);
                    }
                    if (readFromS3) {
                        for (String key : s3KeysBatch) {
                            // 构建目标路径：将 "sync-global/" 替换为 "processed/"
                            // 例如: "sync-global/ext3_iot/file.csv" -> "processed/ext3_iot/file.csv"
                            if (key.startsWith(sourcePrefix)) {
                                String relativePath = key.substring(sourcePrefix.length());
                                String destinationKey = processedPrefix + relativePath;

                                try {
                                    s3Service.moveFile(key, destinationKey);
                                    //log.info("已将 S3 文件 '{}' 移动到 '{}'", key, destinationKey);
                                } catch (Exception e) {
                                    log.error("移动 S3 文件 '{}' 到 '{}' 失败：{}", key, destinationKey, e.getMessage(), e);
                                }
                            } else {
                                log.warn("S3 文件 '{}' 的路径不符合预期的前缀 '{}'，无法移动。", key, sourcePrefix);
                            }
                        }
                    }
                } else {
                    log.warn("批次 {} 没有生成任何消息，跳过发送和时间戳更新。", i);
                }

            } catch (Exception e) {
                log.error("处理 {} 批次 {} 失败，跳过该批次。", type, i, e);
            } finally {
                if (tempDir != null && Files.exists(tempDir)) {
                    try {
                        Files.walk(tempDir)
                                .sorted(java.util.Comparator.reverseOrder())
                                .map(Path::toFile)
                                .forEach(File::delete);
                        log.debug("清理 {} 批次 {} 的临时目录: {}", type, i, tempDir.toAbsolutePath());
                    } catch (IOException e) {
                        log.error("清理 {} 批次 {} 的临时目录失败: {}", type, i, e.getMessage(), e);
                    }
                }
            }
        }
    }

    /**
     * 处理EMIX (RTEM) 数据。
     */
    private List<PropertyPostMessage> processEmixData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        List<RtemData> rtemDataList = (List<RtemData>) data.get("RTEM");
        if (rtemDataList != null) {
            rtemDataList.forEach(rtemData -> {
                messages.addAll(ElectricityMessageGenerator.createAllElectricityMessages(rtemData));
                messages.addAll(CAMessageGenerator.createAllCAMessages(rtemData));
                messages.addAll(SteamMessageGenerator.createAllSteamMessages(rtemData));
                messages.addAll(UnbalanceMessageGenerator.createAllUnbalanceMessages(rtemData));
            });
        }
        return messages;
    }

    /**
     * 处理ELC (ELCM) 数据。
     */
    private List<PropertyPostMessage> processELCData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        List<ElcMsData> elcMsDataList = (List<ElcMsData>) data.get("ELCM");
        if (elcMsDataList != null) {
            elcMsDataList.forEach(elcMsData -> {
                messages.addAll(Elec1000MsMessageGenerator.createMessages(elcMsData));
            });
        }
        return messages;
    }

    private List<PropertyPostMessage> processPLCData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        List<PlcData> plcDataList = (List<PlcData>) data.get("PLC");
        if (plcDataList != null) {
            plcDataList.forEach(plcData -> {
                messages.addAll(PlcTempMessageGenerator.createAllSteamMessages(plcData));
            });
        }
        return messages;
    }
    private List<PropertyPostMessage> processRTMCData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        List<ExtRtmcData> rtemDataList = (List<ExtRtmcData>) data.get("RTMC");
        if (rtemDataList != null) {
            rtemDataList.forEach(rtemData -> {
                messages.addAll(RtmcExtMessageGenerator.createAllRtmcMessages(rtemData));
            });
        }
        return messages;
    }
    private List<PropertyPostMessage> processVIBRATIONData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        List<VibData> vibDataList = (List<VibData>) data.get("VIBRATION");
        if (vibDataList != null) {
            vibDataList.forEach(vibData -> {
                messages.addAll(VIBMessageGenerator.createMessages(vibData));
            });
        }
        return messages;
    }
    /**
     * 处理EXT3 (PH 和 压力) 数据。
     */
    private List<PropertyPostMessage> processExtData(Map<String, List<?>> data) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        List<PHData> phDataList = (List<PHData>) data.get("EXT3");
        if (phDataList != null) {
            phDataList.forEach(phData -> {
                messages.addAll(PhMessageGenerator.createPhMessages(phData));
                messages.addAll(PressureMessageGenerator.createPressureMessages(phData));
                messages.addAll(CurrentMessageGenerator.createCurrentMessages(phData));
                messages.addAll(LineInProdMessageGenerator.createMessages(phData));
                messages.addAll(ExtSpeedMessageGenerator.createCurrentMessages(phData));
            });
        }
        return messages;
    }

    /**
     * 从S3对象键中解析时间戳。
     *
     * @param s3Key S3对象键。
     * @return 标准化时间戳 (yyyyMMddHHmmss)，如果解析失败则返回null。
     */
    public String parseTimestampFromS3Key(String s3Key) {
        String fileName = s3Key.substring(s3Key.lastIndexOf('/') + 1);
        return parseTimestampFromString(fileName);
    }

    /**
     * 从文件名字符串中解析时间戳（线程安全）。
     *
     * @param filename 文件名字符串。
     * @return 标准化时间戳 (yyyyMMddHHmmss)，如果解析失败则返回null。
     */
    public String parseTimestampFromString(String filename) {
        Matcher matcher = PATTERN.matcher(filename);
        if (!matcher.matches()) {
            return null;
        }

        try {
            // 根据匹配到的组获取时间戳并拼接
            if (matcher.group(1) != null) { // YYYYMMDD_HHMMSS
                String yyyyMMdd = matcher.group(1) + matcher.group(2) + matcher.group(3);
                String HHmmss = matcher.group(4) + matcher.group(5) + matcher.group(6);
                return validateTimestamp(yyyyMMdd + HHmmss);
            } else if (matcher.group(7) != null) { // YYYY-MM-DD-HH-MM-SS (generic)
                String yyyyMMdd = matcher.group(7) + matcher.group(8) + matcher.group(9);
                String HHmmss = matcher.group(10) + matcher.group(11) + matcher.group(12);
                return validateTimestamp(yyyyMMdd + HHmmss);
            } else if (matcher.group(13) != null) { // pul_mixer-plc-1000ms-CNP04_YYYY-MM-DD-HH-MM-SS
                String yyyyMMdd = matcher.group(13) + matcher.group(14) + matcher.group(15);
                String HHmmss = matcher.group(16) + matcher.group(17) + matcher.group(18);
                return validateTimestamp(yyyyMMdd + HHmmss);
            } else {
                return null;
            }
        } catch (Exception e) {
            log.warn("文件名时间戳解析失败：{}", filename, e);
            return null;
        }
    }

    /**
     * 验证时间戳字符串的有效性。
     */
    private String validateTimestamp(String timestamp) {
        if (timestamp.length() != 14) return null;

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
            sdf.setLenient(false);
            sdf.parse(timestamp);
            return timestamp;
        } catch (ParseException e) {
            log.debug("无效时间戳：{}", timestamp);
            return null;
        }
    }

//    /**
//     * 根据'readFromS3'标志从S3或本地目录处理文件。
//     * 实现增量更新：只处理时间戳晚于上次处理时间戳的文件。
//     *
//     * @param sourcePath S3前缀或本地目录路径。
//     * @param type       文件类型 (例如, "RTEM", "EXT3", "ELCM")。
//     * @return ProcessingResult 包含 PropertyPostMessage结果列表和临时目录路径。
//     * @throws Exception 如果文件处理过程中发生错误。
//     */
//    private ProcessingResult processFiles(String sourcePath, String type) throws Exception {
//        log.debug("开始处理 {} 类型文件，来源: {}", type, sourcePath);
//        List<PropertyPostMessage> messages = new ArrayList<>();
//        Path tempDir = null;
//        final AtomicReference<String> overallLatestTimestamp = new AtomicReference<>(null); // 用于收集批次内最新文件的时间戳
//
//        try {
//            // 从Redis获取上次处理的最新时间戳
//            String lastProcessedTimestamp = withRedisRetry(() -> phDataUpdater.getLatestTimestamp(type));
//            log.debug("上次处理的 {} 类型时间戳: {}", type, lastProcessedTimestamp != null ? lastProcessedTimestamp : "无");
//
//            List<Path> filesToProcess = new ArrayList<>();
//
//            if (readFromS3) {
//                // S3处理逻辑
//                // 在临时目录名中加入 type 以确保并发执行时的唯一性
//                tempDir = Files.createTempDirectory("s3-batch-process-" + type + "-");
//                log.debug("创建临时目录: {}", tempDir.toAbsolutePath());
//
//                List<String> s3ObjectKeys = s3Service.listObjects(sourcePath);
//
//                if (s3ObjectKeys.isEmpty()) {
//                    log.warn("S3 前缀 '{}' 下没有找到任何文件。跳过处理。", sourcePath);
//                    // 即使没有文件，也返回已创建的临时目录和空的最新时间戳
//                    return new ProcessingResult(messages, tempDir, null);
//                }
//
//                for (String key : s3ObjectKeys) {
//                    String timestampFromFile = parseTimestampFromS3Key(key);
//                    // 仅处理时间戳有效且晚于上次处理时间戳的文件
//                    if (timestampFromFile != null && (lastProcessedTimestamp == null || timestampFromFile.compareTo(lastProcessedTimestamp) > 0)) {
//                        String fileName = key.substring(key.lastIndexOf('/') + 1);
//                        Path tempFilePath = tempDir.resolve(fileName);
//                        log.debug("下载 S3 文件 '{}' 到临时路径 '{}'", key, tempFilePath.toAbsolutePath());
//                        s3Service.downloadFileToPath(key, tempFilePath);
//                        filesToProcess.add(tempFilePath);
//
//                        // 更新本次处理的最新文件时间戳 (只在内存中)
//                        if (overallLatestTimestamp.get() == null || timestampFromFile.compareTo(overallLatestTimestamp.get()) > 0) {
//                            overallLatestTimestamp.set(timestampFromFile);
//                        }
//                    } else {
//                        log.debug("跳过文件 '{}'，其时间戳 '{}' 不晚于上次处理时间戳 '{}'", key, timestampFromFile, lastProcessedTimestamp != null ? lastProcessedTimestamp : "N/A");
//                    }
//                }
//            } else {
//                // 本地文件系统处理逻辑：复制到临时目录再解析
//                tempDir = Files.createTempDirectory("local-batch-process-" + type + "-"); // 加 type 以确保唯一性
//                log.debug("为本地文件处理创建临时目录: {}", tempDir.toAbsolutePath());
//
//                Path localDirPath = Paths.get(sourcePath);
//                try {
//                    localDirPath = UnifiedCsvParser.validateDirectory(sourcePath);
//                } catch (IOException e) {
//                    log.error("本地目录校验失败: {}", sourcePath, e);
//                    throw e;
//                }
//
//                try (Stream<Path> stream = Files.list(localDirPath)) {
//                    Path finalTempDir = tempDir; // effectively final copy for lambda
//                    String finalLastProcessedTimestamp = lastProcessedTimestamp;
//                    stream.filter(path -> {
//                                String filename = path.getFileName().toString();
//                                return filename.endsWith(".csv") && Files.isRegularFile(path);
//                            })
//                            .forEach(path -> {
//                                String timestampFromFile = parseTimestampFromString(path.getFileName().toString());
//                                // 仅处理时间戳有效且晚于上次处理时间戳的文件
//                                if (timestampFromFile != null && (finalLastProcessedTimestamp == null || timestampFromFile.compareTo(finalLastProcessedTimestamp) > 0)) {
//                                    try {
//                                        // 将筛选后的文件复制到临时目录
//                                        Path tempFilePath = finalTempDir.resolve(path.getFileName());
//                                        Files.copy(path, tempFilePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
//                                        filesToProcess.add(tempFilePath);
//                                        log.debug("复制本地文件 '{}' 到临时路径 '{}'", path.getFileName(), tempFilePath.toAbsolutePath());
//                                    } catch (IOException e) {
//                                        log.error("复制本地文件失败: {}", path.getFileName(), e);
//                                    }
//
//                                    // 更新本次处理的最新文件时间戳 (只在内存中)
//                                    if (overallLatestTimestamp.get() == null || timestampFromFile.compareTo(overallLatestTimestamp.get()) > 0) {
//                                        overallLatestTimestamp.set(timestampFromFile);
//                                    }
//                                } else {
//                                    log.debug("跳过文件 '{}'，其时间戳 '{}' 不晚于上次处理时间戳 '{}'", path.getFileName(), timestampFromFile, finalLastProcessedTimestamp != null ? finalLastProcessedTimestamp : "N/A");
//                                }
//                            });
//                }
//            }
//
//            if (filesToProcess.isEmpty()) {
//                log.info("在源 '{}' 下没有找到新的 {} 类型文件需要处理。", sourcePath, type);
//                // 即使没有文件，也返回已创建的临时目录和空的最新时间戳
//                return new ProcessingResult(messages, tempDir, null);
//            }
//
//            // 打印待处理文件的数量
//            log.info("类型 '{}' 待处理文件数量: {}", type, filesToProcess.size());
//
//            // 使用UnifiedCsvParser处理收集到的文件
//            String parserInputPath = tempDir.toString();
//
//            // 根据文件类型调用不同的处理逻辑
//            switch (type) {
//                case "RTEM":
//                    messages = (List<PropertyPostMessage>) withRedisRetry(() -> {
//                        Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(parserInputPath);
//                        return processEmixData(data);
//                    });
//                    break;
//                case "EXT3":
//                    messages = (List<PropertyPostMessage>) withRedisRetry(() -> {
//                        Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(parserInputPath);
//                        return processExtData(data);
//                    });
//                    break;
//                case "ELCM":
//                    messages = (List<PropertyPostMessage>) withRedisRetry(() -> {
//                        Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(parserInputPath);
//                        return processELCData(data);
//                    });
//                    break;
//                default:
//                    log.warn("未知的文件处理类型: {}", type);
//                    break;
//            }
//
//            log.debug("文件处理完成: {}", type);
//            // 返回包含消息、临时目录和批次最新时间戳的结果
//            return new ProcessingResult(messages, tempDir, overallLatestTimestamp.get());
//
//        } catch (IOException e) {
//            log.error("处理文件时发生 IO 错误 (来源: {}): {}", sourcePath, e.getMessage(), e);
//            // 即使发生异常，也尝试返回已创建的 tempDir，以便外部可以清理
//            // 注意：如果 tempDir 在此之前都未能成功创建，这里会返回 null
//            throw new Exception("文件处理失败: 无法下载或解析文件。", e);
//        } catch (Exception e) {
//            log.error("处理文件时发生未知错误 (来源: {}): {}", sourcePath, e.getMessage(), e);
//            throw e;
//        }
//        // 不再在 processFiles 的 finally 块中清理 tempDir
//    }

    /**
     * 主处理方法，依次处理各类数据
     */
    // If used with @Scheduled, remove this comment.
    // @Scheduled(cron = "${app.schedule.cron}")
    public void postPropertyData() {
        log.info("设备信息执行开始 {}", LocalDateTime.now());
        List<CompletableFuture<ProcessingResult>> futures = new ArrayList<>();
        List<PropertyPostMessage> allMessages = new ArrayList<>();
        List<Path> tempDirsToClean = Collections.synchronizedList(new ArrayList<>());
        Map<String, String> latestTimestampsByType = new ConcurrentHashMap<>();

        try {
            Map<String, String> lastProcessedTimestamps = new ConcurrentHashMap<>();
            withRedisRetry(() -> {
                lastProcessedTimestamps.put("ELCM", phDataUpdater.getLatestTimestamp("ELCM"));
                lastProcessedTimestamps.put("RTEM", phDataUpdater.getLatestTimestamp("RTEM"));
                lastProcessedTimestamps.put("EXT3", phDataUpdater.getLatestTimestamp("EXT3"));
                return null;
            });

            futures.add(CompletableFuture.supplyAsync(() -> {
                try {
                    String lastTimestamp = lastProcessedTimestamps.get("ELCM");
                    ProcessingResult result = processFiles(readFromS3 ? S3_ELECTRICITY_MS_PREFIX : LOCAL_ELECTRICITY_MS_DIR, "ELCM", lastTimestamp);
                    synchronized (allMessages) {
                        allMessages.addAll(result.messages);
                    }
                    tempDirsToClean.add(result.tempDir);
                    if (result.latestTimestampInBatch != null) {
                        latestTimestampsByType.merge("ELCM", result.latestTimestampInBatch, (oldVal, newVal) ->
                                oldVal == null || newVal.compareTo(oldVal) > 0 ? newVal : oldVal);
                    }
                    return result;
                } catch (Exception e) {
                    log.error("处理 ELCM 数据失败: {}", e.getMessage(), e);
                    return null;
                }
            }, executorService));

            futures.add(CompletableFuture.supplyAsync(() -> {
                try {
                    String lastTimestamp = lastProcessedTimestamps.get("RTEM");
                    ProcessingResult result = processFiles(readFromS3 ? S3_ELECTRICITY_PREFIX : LOCAL_ELECTRICITY_DIR, "RTEM", lastTimestamp);
                    synchronized (allMessages) {
                        allMessages.addAll(result.messages);
                    }
                    tempDirsToClean.add(result.tempDir);
                    if (result.latestTimestampInBatch != null) {
                        latestTimestampsByType.merge("RTEM", result.latestTimestampInBatch, (oldVal, newVal) ->
                                oldVal == null || newVal.compareTo(oldVal) > 0 ? newVal : oldVal);
                    }
                    return result;
                } catch (Exception e) {
                    log.error("处理 RTEM 数据失败: {}", e.getMessage(), e);
                    return null;
                }
            }, executorService));

            futures.add(CompletableFuture.supplyAsync(() -> {
                try {
                    String lastTimestamp = lastProcessedTimestamps.get("EXT3");
                    ProcessingResult result = processFiles(readFromS3 ? S3_PRESSURE_PH_PREFIX : LOCAL_PRESSURE_PH_DIR, "EXT3", lastTimestamp);
                    synchronized (allMessages) {
                        allMessages.addAll(result.messages);
                    }
                    tempDirsToClean.add(result.tempDir);
                    if (result.latestTimestampInBatch != null) {
                        latestTimestampsByType.merge("EXT3", result.latestTimestampInBatch, (oldVal, newVal) ->
                                oldVal == null || newVal.compareTo(oldVal) > 0 ? newVal : oldVal);
                    }
                    return result;
                } catch (Exception e) {
                    log.error("处理 EXT3 数据失败: {}", e.getMessage(), e);
                    return null;
                }
            }, executorService));

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

            log.info("属性数据处理完成. 总消息数: {}", allMessages.size());

            if (!allMessages.isEmpty()) {
                sendToKafka(allMessages, "");
                log.info("已发送 {} 条消息到Kafka", allMessages.size());

                if (!latestTimestampsByType.isEmpty()) {
                    log.info("集中更新最新处理时间戳到 Redis: {}", latestTimestampsByType);
                    withRedisRetry(() -> {
                        latestTimestampsByType.forEach((type, timestamp) -> {
                            phDataUpdater.updateLatestTimestamp(type, timestamp);
                        });
                        return null;
                    });
                }
            } else {
                log.info("没有消息需要发送到Kafka或更新时间戳。");
            }
        } catch (Exception e) {
            log.error("postPropertyData 整体处理失败: {}", e.getMessage(), e);
        } finally {
            for (Path tempDir : tempDirsToClean) {
                if (tempDir != null && Files.exists(tempDir)) {
                    log.debug("开始清理临时目录: {}", tempDir.toAbsolutePath());
                    try {
                        Files.walk(tempDir)
                                .sorted(java.util.Comparator.reverseOrder())
                                .map(Path::toFile)
                                .forEach(File::delete);
                        log.debug("临时目录清理完成: {}", tempDir.toAbsolutePath());
                    } catch (IOException e) {
                        log.error("清理临时目录失败: {}", e.getMessage(), e);
                    }
                }
            }
            log.info("设备信息执行完毕 {}", LocalDateTime.now());
        }
    }

    /**
     * 【已修改】处理 ELCM 数据的方法
     */
    // @Scheduled(cron = "${app.schedule.elcm-cron}")
    public void postElcmPropertyData() {
        log.info("处理ELCM数据任务开始 {}", LocalDateTime.now());
        Path tempDirToClean = null;
        try {
            // 核心修改: 在处理前从 Redis 获取最新时间戳
            String lastProcessedTimestamp = withRedisRetry(() -> phDataUpdater.getLatestTimestamp("ELCM"));

            // 将时间戳作为参数传入 processFiles 方法
            ProcessingResult result = processFiles(readFromS3 ? S3_ELECTRICITY_MS_PREFIX : LOCAL_ELECTRICITY_MS_DIR, "ELCM", lastProcessedTimestamp);
            tempDirToClean = result.tempDir;

            if (!result.messages.isEmpty()) {
                sendToKafka(result.messages, "ELCM");
                // 核心修改: 在发送成功后，更新 Redis 中的时间戳
                if (result.latestTimestampInBatch != null) {
                    withRedisRetry(() -> {
                        phDataUpdater.updateLatestTimestamp("ELCM", result.latestTimestampInBatch);
                        return null;
                    });
                    log.info("更新ELCM最新时间戳到Redis: {}", result.latestTimestampInBatch);
                }
            }
        } catch (Exception e) {
            log.error("处理ELCM数据失败: {}", e.getMessage(), e);
        } finally {
            // 清理临时目录
            if (tempDirToClean != null && Files.exists(tempDirToClean)) {
                try {
                    Files.walk(tempDirToClean)
                            .sorted(java.util.Comparator.reverseOrder())
                            .map(Path::toFile)
                            .forEach(File::delete);
                } catch (IOException e) {
                    log.error("清理ELCM数据临时目录失败: {}", e.getMessage(), e);
                }
            }
            log.info("处理ELCM数据任务结束 {}", LocalDateTime.now());
        }
    }

    /**
     * 【已修改】处理 RTEM 数据的方法
     */
    // @Scheduled(cron = "${app.schedule.rtem-cron}")
    public void postRtemPropertyData() {
        log.info("处理RTEM数据任务开始 {}", LocalDateTime.now());
        Path tempDirToClean = null;
        try {
            // 核心修改: 在处理前从 Redis 获取最新时间戳
            String lastProcessedTimestamp = withRedisRetry(() -> phDataUpdater.getLatestTimestamp("RTEM"));

            // 将时间戳作为参数传入 processFiles 方法
            ProcessingResult result = processFiles(readFromS3 ? S3_ELECTRICITY_PREFIX : LOCAL_ELECTRICITY_DIR, "RTEM", lastProcessedTimestamp);
            tempDirToClean = result.tempDir;

            if (!result.messages.isEmpty()) {
                sendToKafka(result.messages, "RTEM");
                // 核心修改: 在发送成功后，更新 Redis 中的时间戳
                if (result.latestTimestampInBatch != null) {
                    withRedisRetry(() -> {
                        phDataUpdater.updateLatestTimestamp("RTEM", result.latestTimestampInBatch);
                        return null;
                    });
                    log.info("更新RTEM最新时间戳到Redis: {}", result.latestTimestampInBatch);
                }
            }
        } catch (Exception e) {
            log.error("处理RTEM数据失败: {}", e.getMessage(), e);
        } finally {
            // 清理临时目录
            if (tempDirToClean != null && Files.exists(tempDirToClean)) {
                try {
                    Files.walk(tempDirToClean)
                            .sorted(java.util.Comparator.reverseOrder())
                            .map(Path::toFile)
                            .forEach(File::delete);
                } catch (IOException e) {
                    log.error("清理RTEM数据临时目录失败: {}", e.getMessage(), e);
                }
            }
            log.info("处理RTEM数据任务结束 {}", LocalDateTime.now());
        }
    }

    /**
     * 【已修改】处理 EXT3 数据的方法
     */
    // @Scheduled(cron = "${app.schedule.ext3-cron}")
//    public void postExt3PropertyData() {
//        log.info("处理EXT3数据任务开始 {}", LocalDateTime.now());
//        Path tempDirToClean = null;
//        try {
//            // 核心修改: 在处理前从 Redis 获取最新时间戳
//            String lastProcessedTimestamp = withRedisRetry(() -> phDataUpdater.getLatestTimestamp("EXT3"));
//
//            // 将时间戳作为参数传入 processFiles 方法
//            ProcessingResult result = processFiles(readFromS3 ? S3_PRESSURE_PH_PREFIX : LOCAL_PRESSURE_PH_DIR, "EXT3", lastProcessedTimestamp);
//            tempDirToClean = result.tempDir;
//
//            if (!result.messages.isEmpty()) {
//                sendToKafka(result.messages, "EXT3");
//                // 核心修改: 在发送成功后，更新 Redis 中的时间戳
//                if (result.latestTimestampInBatch != null) {
//                    withRedisRetry(() -> {
//                        phDataUpdater.updateLatestTimestamp("EXT3", result.latestTimestampInBatch);
//                        return null;
//                    });
//                    log.info("更新EXT3最新时间戳到Redis: {}", result.latestTimestampInBatch);
//                }
//            }
//        } catch (Exception e) {
//            log.error("处理EXT3数据失败: {}", e.getMessage(), e);
//        } finally {
//            // 清理临时目录
//            if (tempDirToClean != null && Files.exists(tempDirToClean)) {
//                try {
//                    Files.walk(tempDirToClean)
//                            .sorted(java.util.Comparator.reverseOrder())
//                            .map(Path::toFile)
//                            .forEach(File::delete);
//                } catch (IOException e) {
//                    log.error("清理EXT3数据临时目录失败: {}", e.getMessage(), e);
//                }
//            }
//            log.info("处理EXT3数据任务结束 {}", LocalDateTime.now());
//        }
//    }

    /**
     * 【新增/重构】处理 EXT3 数据的方法，采用分批处理逻辑，且无参数。
     */
    public void postExt3PropertyDataBatch() {
        log.info("处理EXT3数据任务开始 {}", LocalDateTime.now());
        List<Path> allFilesToProcess = new ArrayList<>();
        List<String> s3ObjectKeys = new ArrayList<>();
        Path rootTempDir = null;

        try {
            // 1. 内部获取数据源路径和上次处理时间戳
            String sourcePath = readFromS3 ? S3_PRESSURE_PH_PREFIX : LOCAL_PRESSURE_PH_DIR;
            String lastProcessedTimestamp = withRedisRetry(() -> phDataUpdater.getLatestTimestamp("EXT3"));
            log.debug("上次处理的 EXT3 类型时间戳: {}", lastProcessedTimestamp != null ? lastProcessedTimestamp : "无");

            // 2. 获取所有待处理的文件/S3对象列表
            if (readFromS3) {
                s3ObjectKeys = s3Service.listObjects(sourcePath).stream()
                        .filter(key -> {
                            String timestamp = parseTimestampFromS3Key(key);
                            return timestamp != null && (lastProcessedTimestamp == null || timestamp.compareTo(lastProcessedTimestamp) > 0);
                        })
                        .sorted(Comparator.comparing(this::parseTimestampFromS3Key)) // 确保按时间顺序处理
                        .collect(Collectors.toList());
            } else {
                Path localDirPath = Paths.get(sourcePath);
                try (Stream<Path> stream = Files.list(localDirPath)) {
                    allFilesToProcess = stream.filter(path -> {
                                String filename = path.getFileName().toString();
                                String timestamp = parseTimestampFromString(filename);
                                return filename.endsWith(".csv") && Files.isRegularFile(path) &&
                                        (timestamp != null && (lastProcessedTimestamp == null || timestamp.compareTo(lastProcessedTimestamp) > 0));
                            })
                            .sorted(Comparator.comparing(path -> parseTimestampFromString(path.getFileName().toString()))) // 确保按时间顺序处理
                            .collect(Collectors.toList());
                }
            }

            if ((readFromS3 && s3ObjectKeys.isEmpty()) || (!readFromS3 && allFilesToProcess.isEmpty())) {
                log.info("在源 '{}' 下没有找到新的 EXT3 类型文件需要处理。", sourcePath);
                return;
            }

            log.info("EXT3 待处理文件总数: {}", readFromS3 ? s3ObjectKeys.size() : allFilesToProcess.size());

            // 3. 初始化用于批处理的循环
            int totalFiles = readFromS3 ? s3ObjectKeys.size() : allFilesToProcess.size();
            /**
             * 【已修改】处理 EXT3 数据的方法, 采用分批处理逻辑
             */
            int batchSize = 1000;
            for (int i = 0; i < totalFiles; i += batchSize) {
                List<String> s3KeysBatch = readFromS3 ? s3ObjectKeys.subList(i, Math.min(i + batchSize, totalFiles)) : null;
                List<Path> filesBatch = !readFromS3 ? allFilesToProcess.subList(i, Math.min(i + batchSize, totalFiles)) : null;

                Path tempDir = null;
                String latestTimestampInBatch = null;

                try {
                    // 4. 为当前批次创建临时目录
                    tempDir = Files.createTempDirectory("ext3-batch-process-" + i + "-");// NOSONAR
                    log.debug("为批次 {} 创建临时目录: {}", i, tempDir.toAbsolutePath());

                    // 5. 下载/复制当前批次的文件
                    if (readFromS3) {
                        for (String key : s3KeysBatch) {
                            String fileName = key.substring(key.lastIndexOf('/') + 1);
                            Path tempFilePath = tempDir.resolve(fileName);
                            s3Service.downloadFileToPath(key, tempFilePath);
                            latestTimestampInBatch = parseTimestampFromS3Key(key); // 更新批次内最新时间戳
                        }
                    } else {
                        for (Path file : filesBatch) {
                            Path tempFilePath = tempDir.resolve(file.getFileName());
                            Files.copy(file, tempFilePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                            latestTimestampInBatch = parseTimestampFromString(file.getFileName().toString()); // 更新批次内最新时间戳
                        }
                    }

                    // 6. 解析当前批次的文件并生成消息
                    Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(tempDir.toString());
                    List<PropertyPostMessage> messages = processExtData(data);

                    if (!messages.isEmpty()) {
                        // 7. 发送当前批次的消息到 Kafka
                        sendToKafka(messages, "EXT3");

                        // 8. 成功发送后，立即更新 Redis 中的时间戳
                        if (latestTimestampInBatch != null) {
                            String finalLatestTimestampInBatch = latestTimestampInBatch;
                            withRedisRetry(() -> {
                                phDataUpdater.updateLatestTimestamp("EXT3", finalLatestTimestampInBatch);
                                return null;
                            });
                            log.info("更新EXT3最新时间戳到Redis: {}", latestTimestampInBatch);
                        }
                    } else {
                        log.warn("批次 {} 没有生成任何消息，跳过发送和时间戳更新。", i);
                    }

                } catch (Exception e) {
                    log.error("处理EXT3批次 {} 失败，跳过该批次。", i, e);
                } finally {
                    // 9. 清理当前批次的临时目录
                    if (tempDir != null && Files.exists(tempDir)) {
                        try {
                            Files.walk(tempDir)
                                    .sorted(java.util.Comparator.reverseOrder())
                                    .map(Path::toFile)
                                    .forEach(File::delete);
                            log.debug("清理 EXT3 批次 {} 的临时目录: {}", i, tempDir.toAbsolutePath());
                        } catch (IOException e) {
                            log.error("清理 EXT3 批次 {} 的临时目录失败: {}", i, e.getMessage(), e);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("处理EXT3数据任务整体失败: {}", e.getMessage(), e);
        } finally {
            log.info("处理EXT3数据任务结束 {}", LocalDateTime.now());
        }
    }

    /**
     * 根据'readFromS3'标志从S3或本地目录处理文件。
     * 实现增量更新：只处理时间戳晚于上次处理时间戳的文件。
     *
     * @param sourcePath             S3前缀或本地目录路径。
     * @param type                   文件类型 (例如, "RTEM", "EXT3", "ELCM")。
     * @param lastProcessedTimestamp 上次处理的最新时间戳，从外部传入。
     * @return ProcessingResult 包含 PropertyPostMessage结果列表和临时目录路径。
     * @throws Exception 如果文件处理过程中发生错误。
     */
    private ProcessingResult processFiles(String sourcePath, String type, String lastProcessedTimestamp) throws Exception {
        log.debug("开始处理 {} 类型文件，来源: {}", type, sourcePath);
        List<PropertyPostMessage> messages = new ArrayList<>();
        Path tempDir = null;
        final AtomicReference<String> overallLatestTimestamp = new AtomicReference<>(null);

        try {
            log.debug("上次处理的 {} 类型时间戳: {}", type, lastProcessedTimestamp != null ? lastProcessedTimestamp : "无");

            List<Path> filesToProcess = new ArrayList<>();

            if (readFromS3) {
                // S3处理逻辑
                tempDir = Files.createTempDirectory("s3-batch-process-" + type + "-");// NOSONAR
                log.debug("创建临时目录: {}", tempDir.toAbsolutePath());

                List<String> s3ObjectKeys = s3Service.listObjects(sourcePath);
                if (s3ObjectKeys.isEmpty()) {
                    log.warn("S3 前缀 '{}' 下没有找到任何文件。跳过处理。", sourcePath);
                    return new ProcessingResult(messages, tempDir, null);
                }

                for (String key : s3ObjectKeys) {
                    String timestampFromFile = parseTimestampFromS3Key(key);
                    if (timestampFromFile != null && (lastProcessedTimestamp == null || timestampFromFile.compareTo(lastProcessedTimestamp) > 0)) {
                        String fileName = key.substring(key.lastIndexOf('/') + 1);
                        Path tempFilePath = tempDir.resolve(fileName);
                        log.debug("下载 S3 文件 '{}' 到临时路径 '{}'", key, tempFilePath.toAbsolutePath());
                        s3Service.downloadFileToPath(key, tempFilePath);
                        filesToProcess.add(tempFilePath);
                        if (overallLatestTimestamp.get() == null || timestampFromFile.compareTo(overallLatestTimestamp.get()) > 0) {
                            overallLatestTimestamp.set(timestampFromFile);
                        }
                    } else {
                        log.debug("跳过文件 '{}'，其时间戳 '{}' 不晚于上次处理时间戳 '{}'", key, timestampFromFile, lastProcessedTimestamp != null ? lastProcessedTimestamp : "N/A");
                    }
                }
            } else {
                // 本地文件系统处理逻辑：复制到临时目录再解析
                tempDir = Files.createTempDirectory("local-batch-process-" + type + "-");// NOSONAR
                log.debug("为本地文件处理创建临时目录: {}", tempDir.toAbsolutePath());

                Path localDirPath = Paths.get(sourcePath);
                try {
                    localDirPath = UnifiedCsvParser.validateDirectory(sourcePath);
                } catch (IOException e) {
                    log.error("本地目录校验失败: {}", sourcePath, e);
                    throw e;
                }

                try (Stream<Path> stream = Files.list(localDirPath)) {
                    Path finalTempDir = tempDir;
                    String finalLastProcessedTimestamp = lastProcessedTimestamp;
                    stream.filter(path -> {
                                String filename = path.getFileName().toString();
                                return filename.endsWith(".csv") && Files.isRegularFile(path);
                            })
                            .forEach(path -> {
                                String timestampFromFile = parseTimestampFromString(path.getFileName().toString());
                                if (timestampFromFile != null && (finalLastProcessedTimestamp == null || timestampFromFile.compareTo(finalLastProcessedTimestamp) > 0)) {
                                    try {
                                        Path tempFilePath = finalTempDir.resolve(path.getFileName());
                                        Files.copy(path, tempFilePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                                        filesToProcess.add(tempFilePath);
                                        log.debug("复制本地文件 '{}' 到临时路径 '{}'", path.getFileName(), tempFilePath.toAbsolutePath());
                                    } catch (IOException e) {
                                        log.error("复制本地文件失败: {}", path.getFileName(), e);
                                    }
                                    if (overallLatestTimestamp.get() == null || timestampFromFile.compareTo(overallLatestTimestamp.get()) > 0) {
                                        overallLatestTimestamp.set(timestampFromFile);
                                    }
                                } else {
                                    log.debug("跳过文件 '{}'，其时间戳 '{}' 不晚于上次处理时间戳 '{}'", path.getFileName(), timestampFromFile, finalLastProcessedTimestamp != null ? finalLastProcessedTimestamp : "N/A");
                                }
                            });
                }
            }

            if (filesToProcess.isEmpty()) {
                log.info("在源 '{}' 下没有找到新的 {} 类型文件需要处理。", sourcePath, type);
                return new ProcessingResult(messages, tempDir, null);
            }

            log.info("类型 '{}' 待处理文件数量: {}", type, filesToProcess.size());

            String parserInputPath = tempDir.toString();

            switch (type) {
                case "RTEM":
                    messages = (List<PropertyPostMessage>) withRedisRetry(() -> {
                        Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(parserInputPath);
                        return processEmixData(data);
                    });
                    break;
                case "EXT3":
                    messages = (List<PropertyPostMessage>) withRedisRetry(() -> {
                        Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(parserInputPath);
                        return processExtData(data);
                    });
                    break;
                case "ELCM":
                    messages = (List<PropertyPostMessage>) withRedisRetry(() -> {
                        Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(parserInputPath);
                        return processELCData(data);
                    });
                    break;
                default:
                    log.warn("未知的文件处理类型: {}", type);
                    break;
            }

            log.debug("文件处理完成: {}", type);
            return new ProcessingResult(messages, tempDir, overallLatestTimestamp.get());
        } catch (IOException e) {
            log.error("处理文件时发生 IO 错误 (来源: {}): {}", sourcePath, e.getMessage(), e);
            throw new Exception("文件处理失败: 无法下载或解析文件。", e);
        } catch (Exception e) {
            log.error("处理文件时发生未知错误 (来源: {}): {}", sourcePath, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 将消息发送到Kafka。
     */
    private void sendToKafka(List<PropertyPostMessage> messages, String dataType) {
        if (!messages.isEmpty()) {
            new KafkaBatchSender(kafkaTemplate, Channels.PROPERTY_POST_CHANNEL).sendBatchHighPerformance(messages);
            log.info("sendToKafka已发送 {} 条{}消息到Kafka", messages.size(), dataType);
        } else {
            log.info("没有 {} 消息需要发送到Kafka。", dataType);
        }
    }

    /**
     * Redis重试机制。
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
}