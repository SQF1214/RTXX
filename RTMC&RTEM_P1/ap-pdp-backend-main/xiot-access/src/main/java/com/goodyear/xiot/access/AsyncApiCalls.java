//package com.goodyear.xiot.access;
//
//import com.goodyear.xiot.access.csv.UnifiedCsvParser;
//import com.goodyear.xiot.access.dataGenerator.*;
//import com.goodyear.xiot.access.dto.*;
//import com.goodyear.xiot.access.kafka.*;
//import io.lettuce.core.RedisCommandTimeoutException;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.data.redis.RedisConnectionFailureException;
//import org.springframework.kafka.core.KafkaTemplate;
//import org.springframework.stereotype.Component;
//
//import javax.annotation.Resource;
//import java.io.File;
//import java.io.IOException;
//import java.util.*;
//import java.util.concurrent.*;
//import java.util.concurrent.atomic.AtomicInteger;
//import java.util.stream.Collectors;
//
//@Component
//@Slf4j
//public class AsyncApiCalls {
//    public static final String PRESSURE_PH_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\p";
//    //public static final String PRESSURE_PH_DIR = "/main/backend-frontend/access/data/pressure_ph/";
//    public static final String ELECTRICITY_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\e";
//    //public static final String ELECTRICITY_DIR = "/main/backend-frontend/access/data/electricity/";
//    public static final String ELECTRICITY_MS_DIR = "C:\\Users\\linwa\\Desktop\\kafka\\csv\\ems";
//    //public static final String ELECTRICITY_MS_DIR = "/main/backend-frontend/access/data/electricityms/";
//
//    private final KafkaTemplate<String, String> kafkaTemplate;
//    @Resource
//    private PHDataUpdater phDataUpdater;
//
//    public AsyncApiCalls(KafkaTemplate<String, String> kafkaTemplate) {
//        this.kafkaTemplate = kafkaTemplate;
//    }
//
//    public void postPropertyData() {
//        try {
//            // 处理压力和PH数据
//            processPressureAndPhData();
//
//            // 处理电力数据
//            //  processElectricityData();
//
//            // 处理电力秒级数据
//            //   processElectricityData1000Ms();
//
//        } catch (Exception e) {
//            throw new RuntimeException("处理数据失败", e);
//        }
//    }
//
//    private void processElectricityData1000Ms() throws IOException {
//        File electricityDataDir = new File(ELECTRICITY_MS_DIR);
//        File[] files = electricityDataDir.listFiles((d, name) -> name.toLowerCase().endsWith(".csv"));
//
//        if (files == null || files.length == 0) {
//            log.warn("秒级电力数据目录为空: {}", ELECTRICITY_MS_DIR);
//            return;
//        }
//        log.info("秒级电力数据目录为空: {}", ELECTRICITY_MS_DIR);
//        List<PropertyPostMessage> messages = new ArrayList<>();
//
//        for (File file : files) {
//            String filename = file.getName();
////            if (!phDataUpdater.shouldProcessFile(file.getAbsolutePath())) {
////                continue;
////            }
//            try {
//                log.info("处理csv");
//                Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(file.getParentFile().getAbsolutePath());
//                messages.addAll(processELCData(data));
//                log.info("处理csv完成");
//                phDataUpdater.markFileAsProcessed(file.getAbsolutePath());
//            } catch (Exception e) {
//                log.error("处理CSV文件时出错: " + filename, e);
//                throw e;
//            }
//        }
//
//        if (!messages.isEmpty()) {
//            new KafkaBatchSender(kafkaTemplate, Channels.PROPERTY_POST_CHANNEL)
//                    .sendBatch(messages);
//            System.out.println("messages = " + messages);
//        }
//
//    }
//
//    private Collection<? extends PropertyPostMessage> processELCData(Map<String, List<?>> data) {
//        List<PropertyPostMessage> messages = new ArrayList<>();
//
//        // 处理EXT数据（PH和压力）
//        List<ElcMsData> elcMsDataList = (List<ElcMsData>) data.get("ELCM");
//        if (elcMsDataList != null) {
//            elcMsDataList.forEach(elcMsData -> {
//                messages.addAll(Elec1000MsMessageGenerator.createMessages(elcMsData));
//            });
//        }
//        return messages;
//
//    }
//
//    /*   private void processPressureAndPhData() throws IOException {
//           File pressurePhDir = new File(PRESSURE_PH_DIR);
//           File[] pressurePhFiles = pressurePhDir.listFiles((d, name) -> name.toLowerCase().endsWith(".csv"));
//
//           if (pressurePhFiles == null || pressurePhFiles.length == 0) {
//               log.warn("压力和PH数据目录为空: {}", PRESSURE_PH_DIR);
//               return;
//           }
//           log.info("压力和PH数据目录为: {}", PRESSURE_PH_DIR);
//           List<PropertyPostMessage> messages = new ArrayList<>();
//
//           for (File file : pressurePhFiles) {
//               String filename = file.getName();
//               if (!phDataUpdater.shouldProcessFile(file.getAbsolutePath())) {
//                   continue;
//         }
//               try {
//                   log.info("处理csv");
//                   Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(file.getParentFile().getAbsolutePath());
//                   messages.addAll(processExtData(data));
//                   log.info("处理csv完成");
//                   phDataUpdater.markFileAsProcessed(file.getAbsolutePath());
//               } catch (Exception e) {
//                   log.error("处理CSV文件时出错: " + filename, e);
//                   throw e;
//               }
//           }
//
//           if (!messages.isEmpty()) {
//               new KafkaBatchSender(kafkaTemplate, Channels.PROPERTY_POST_CHANNEL)
//                       .sendBatch(messages);
//               System.out.println("messages = " + messages);
//           }
//       }*/
//    private Collection<? extends PropertyPostMessage> processExtData(Map<String, List<?>> data) {
//        List<PropertyPostMessage> messages = new ArrayList<>();
//
//        // 处理EXT数据（PH和压力）
//        List<PHData> phDataList = (List<PHData>) data.get("EXT3");
//        if (phDataList != null) {
//            phDataList.forEach(phData -> {
//                messages.addAll(PhMessageGenerator.createPhMessages(phData));
//                messages.addAll(PressureMessageGenerator.createPressureMessages(phData));
//            });
//        }
//        return messages;
//    }
//
//    /*    private void processElectricityData() throws IOException {
//            File electricityDir = new File(ELECTRICITY_DIR);
//            File[] electricityFiles = electricityDir.listFiles((d, name) -> name.toLowerCase().endsWith(".csv"));
//
//            if (electricityFiles == null || electricityFiles.length == 0) {
//                log.warn("电力数据目录为空: {}", ELECTRICITY_DIR);
//                return;
//            }
//            log.info("电力数据目录为: {}", ELECTRICITY_DIR);
//            List<PropertyPostMessage> messages = new ArrayList<>();
//
//            for (File file : electricityFiles) {
//                String filename = file.getName();
//                if (!phDataUpdater.shouldProcessFile(file.getAbsolutePath())) {
//                    continue;
//                }
//                try {
//                    log.info("处理csv");
//                    Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(file.getParentFile().getAbsolutePath());
//                    messages.addAll(processEmixData(data));
//                    log.info("处理csv完成");
//                    phDataUpdater.markFileAsProcessed(file.getAbsolutePath());
//                } catch (Exception e) {
//                    log.error("处理CSV文件时出错: " + filename, e);
//                    throw e;
//                }
//            }
//
//            if (!messages.isEmpty()) {
//                new KafkaBatchSender(kafkaTemplate, Channels.PROPERTY_POST_CHANNEL)
//                        .sendBatch(messages);
//            }
//        }*/
//    private void processPressureAndPhData() throws Exception {
//        File pressurePhDir = new File(PRESSURE_PH_DIR);
//        File[] pressurePhFiles = pressurePhDir.listFiles((d, name) -> name.toLowerCase().endsWith(".csv"));
//
//        if (pressurePhFiles == null || pressurePhFiles.length == 0) {
//            log.warn("压力和PH数据目录为空: {}", PRESSURE_PH_DIR);
//            return;
//        }
//        // 1. 批量检查文件处理状态
//        Map<String, Boolean> processStatus = phDataUpdater.shouldProcessFilesBatch(
//                Arrays.stream(pressurePhFiles)
//                        .map(File::getAbsolutePath)
//                        .collect(Collectors.toList())
//        );
//
//        List<File> filesToProcess = Arrays.stream(pressurePhFiles)
//                .filter(file -> processStatus.get(file.getAbsolutePath()))
//                .collect(Collectors.toList());
//
//        if (filesToProcess.isEmpty()) {
//            log.info("没有需要处理的压力与PH数据文件");
//            return;
//        }
//
//        log.info("开始处理 {} 个压力与PH数据文件", filesToProcess.size());
//
//        // 2. 动态线程池配置
//        int threadCount = calculateOptimalThreadCount(filesToProcess.size());
//        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
//
//        // 3. 进度跟踪器
//        ProgressTracker tracker = new ProgressTracker(filesToProcess.size());
//
//        // 4. 分批处理
//        int batchSize = Math.min(50, filesToProcess.size());
//        List<List<File>> batches = partitionList(filesToProcess, batchSize);
//
//        List<PropertyPostMessage> allMessages = Collections.synchronizedList(new ArrayList<>());
//        List<String> processedFiles = Collections.synchronizedList(new ArrayList<>());
//
//        for (List<File> batch : batches) {
//            List<Future<List<PropertyPostMessage>>> futures = new ArrayList<>();
//
//            for (File file : batch) {
//                futures.add(executor.submit(() -> {
//                    String filename = file.getName();
//                    try {
//                        log.debug("开始处理压力/PH文件: {}", filename);
//
//                        // 5. 带重试的文件处理
//                        List<PropertyPostMessage> messages = withRedisRetry(() -> {
//                            Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(
//                                    file.getParentFile().getAbsolutePath());
//                            return (List<PropertyPostMessage>) processExtData(data);
//                        });
//
//                        allMessages.addAll(messages);
//                        processedFiles.add(file.getAbsolutePath());
//                        tracker.recordSuccess();
//                        log.debug("压力/PH文件处理完成: {}", filename);
//                        return messages;
//                    } catch (Exception e) {
//                        log.error("处理压力/PH文件出错: " + filename, e);
//                        tracker.recordFailure();
//                        throw e;
//                    } finally {
//                        tracker.updateProgress();
//                    }
//                }));
//            }
//
//            // 等待当前批次完成
//            for (Future<List<PropertyPostMessage>> future : futures) {
//                try {
//                    future.get();
//                } catch (ExecutionException e) {
//                    log.error("压力/PH数据处理批次出错", e);
//                }
//            }
//
//            // 6. 批量标记已处理文件
//            if (!processedFiles.isEmpty()) {
//                withRedisRetry(() -> {
//                    phDataUpdater.markFilesAsProcessedBatch(processedFiles);
//                    return null;
//                });
//                processedFiles.clear();
//            }
//        }
//
//        executor.shutdown();
//
//        // 7. 结果处理
//        log.info("压力与PH数据处理完成: {}", tracker.getSummary());
//        if (!allMessages.isEmpty()) {
//            new KafkaBatchSender(kafkaTemplate, Channels.PROPERTY_POST_CHANNEL)
//                    .sendBatch(allMessages);
//            log.info("已发送 {} 条压力与PH数据消息到Kafka", allMessages.size());
//        }
//    }
//    private void processElectricityData() throws IOException, InterruptedException {
//        File electricityDir = new File(ELECTRICITY_DIR);
//        File[] electricityFiles = electricityDir.listFiles((d, name) -> name.toLowerCase().endsWith(".csv"));
//
//        if (electricityFiles == null || electricityFiles.length == 0) {
//            log.warn("电力数据目录为空: {}", ELECTRICITY_DIR);
//            return;
//        }
//
//        // 1. 批量检查文件处理状态
//        Map<String, Boolean> processStatus = phDataUpdater.shouldProcessFilesBatch(
//                Arrays.stream(electricityFiles)
//                        .map(File::getAbsolutePath)
//                        .collect(Collectors.toList())
//        );
//
//        List<File> filesToProcess = Arrays.stream(electricityFiles)
//                .filter(file -> processStatus.get(file.getAbsolutePath()))
//                .collect(Collectors.toList());
//
//        if (filesToProcess.isEmpty()) {
//            log.info("没有需要处理的电力数据文件");
//            return;
//        }
//
//        log.info("开始处理 {} 个电力数据文件", filesToProcess.size());
//
//        // 2. 动态调整线程池大小
//        int threadCount = Math.min(16, Math.max(4, filesToProcess.size() / 50)); // 每50个文件1个线程，4-16之间
//        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
//
//        // 3. 进度跟踪
//        AtomicInteger processedCount = new AtomicInteger(0);
//        AtomicInteger successCount = new AtomicInteger(0);
//        ProgressTracker tracker = new ProgressTracker(filesToProcess.size());
//
//        // 4. 分批处理 (每批50个文件)
//        int batchSize = 50;
//        List<List<File>> batches = partitionList(filesToProcess, batchSize);
//
//        for (List<File> batch : batches) {
//            List<Future<List<PropertyPostMessage>>> futures = new ArrayList<>();
//            List<PropertyPostMessage> batchResults = Collections.synchronizedList(new ArrayList<>());
//            List<String> processedFiles = Collections.synchronizedList(new ArrayList<>());
//
//            for (File file : batch) {
//                futures.add(executor.submit(() -> {
//                    try {
//                        Map<String, List<?>> data = UnifiedCsvParser.parseAllCSVInDirectory(file.getParentFile().getAbsolutePath());
//                        List<PropertyPostMessage> messages = (List<PropertyPostMessage>) processEmixData(data);
//                        batchResults.addAll(messages);
//                        processedFiles.add(file.getAbsolutePath());
//                        successCount.incrementAndGet();
//                        return messages;
//                    } catch (Exception e) {
//                        log.error("处理文件出错: " + file.getName(), e);
//                        throw e;
//                    } finally {
//                        processedCount.incrementAndGet();
//                        tracker.updateProgress();
//                    }
//                }));
//            }
//
//            // 等待当前批次完成
//            for (Future<List<PropertyPostMessage>> future : futures) {
//                try {
//                    future.get();
//                } catch (ExecutionException e) {
//                    log.error("处理批次出错", e);
//                }
//            }
//
//            // 批量标记已处理文件
//            if (!processedFiles.isEmpty()) {
//                try {
//                    phDataUpdater.markFilesAsProcessedBatch(processedFiles);
//                } catch (Exception e) {
//                    log.error("批量标记文件为已处理失败", e);
//                }
//            }
//        }
//
//        executor.shutdown();
//        log.info("处理完成: 总数={}, 成功={}", filesToProcess.size(), successCount.get());
//    }
//
//    // 辅助方法（与processElectricityData保持一致）
//    private int calculateOptimalThreadCount(int fileCount) {
//        int availableProcessors = Runtime.getRuntime().availableProcessors();
//        return Math.min(Math.max(4, fileCount / 50), availableProcessors * 2);
//    }
//
//    private <T> List<List<T>> partitionList(List<T> list, int size) {
//        List<List<T>> partitions = new ArrayList<>();
//        for (int i = 0; i < list.size(); i += size) {
//            partitions.add(list.subList(i, Math.min(i + size, list.size())));
//        }
//        return partitions;
//    }
//
//    private <T> T withRedisRetry(Callable<T> action) throws Exception {
//        int maxRetries = 3;
//        int retryDelayMs = 1000;
//        Exception lastException = null;
//
//        for (int i = 0; i < maxRetries; i++) {
//            try {
//                return action.call();
//            } catch (RedisCommandTimeoutException | RedisConnectionFailureException e) {
//                lastException = e;
//                log.warn("Redis操作超时，尝试第 {} 次重试...", i + 1);
//                if (i < maxRetries - 1) {
//                    Thread.sleep(retryDelayMs * (i + 1));
//                }
//            }
//        }
//        throw lastException;
//    }
//
//    private static class ProgressTracker {
//        private final int total;
//        private final long startTime;
//        private final AtomicInteger processed = new AtomicInteger();
//        private final AtomicInteger successes = new AtomicInteger();
//        private final AtomicInteger failures = new AtomicInteger();
//
//        ProgressTracker(int total) {
//            this.total = total;
//            this.startTime = System.currentTimeMillis();
//        }
//
//        void recordSuccess() {
//            successes.incrementAndGet();
//        }
//
//        void recordFailure() {
//            failures.incrementAndGet();
//        }
//
//        void updateProgress() {
//            int current = processed.incrementAndGet();
//            if (current % 10 == 0 || current == total) {
//                long elapsedSec = (System.currentTimeMillis() - startTime) / 1000;
//                double progress = current * 100.0 / total;
//                double speed = current / Math.max(1, elapsedSec);
//                long eta = (long) ((total - current) / speed);
//
//                log.info("进度: {}/{} ({}%) | 速度: {}/s | 耗时: {}s | ETA: {}s | 成功: {} 失败: {}",
//                        current, total, String.format("%.1f", progress),
//                        String.format("%.1f", speed), elapsedSec, eta,
//                        successes.get(), failures.get());
//            }
//        }
//
//        String getSummary() {
//            long elapsedSec = (System.currentTimeMillis() - startTime) / 1000;
//            return String.format("总数=%d, 成功=%d, 失败=%d, 总耗时=%ds",
//                    total, successes.get(), failures.get(), elapsedSec);
//        }
//    }
//
//
//
//    private Collection<? extends PropertyPostMessage> processEmixData(Map<String, List<?>> data) {
//        List<PropertyPostMessage> messages = new ArrayList<>();
//        // 处理EMIX数据（电力）
//        List<RtemData> rtemDataList = (List<RtemData>) data.get("RTEM");
//        if (rtemDataList != null) {
//            rtemDataList.forEach(rtemData ->
//                    messages.addAll(ElectricityMessageGenerator.createAllElectricityMessages(rtemData)));
//        }
//
//        return messages;
//    }
//
////    /**
////     * 处理数据（合并EXT和EMIX处理逻辑）
////     */
////    private List<PropertyPostMessage> processData(Map<String, List<?>> data, String filename) {
////        List<PropertyPostMessage> messages = new ArrayList<>();
////
////        // 处理EXT数据（PH和压力）
////        List<PHData> phDataList = (List<PHData>) data.get("EXT3");
////        if (phDataList != null) {
////            phDataList.forEach(phData -> {
////                messages.addAll(PhMessageGenerator.createPhMessages(phData, filename));
////                messages.addAll(PressureMessageGenerator.createPressureMessages(phData, filename));
////            });
////        }
////
////        // 处理EMIX数据（电力）
////        List<RtemData> rtemDataList = (List<RtemData>) data.get("RTEM");
////        if (rtemDataList != null) {
////            rtemDataList.forEach(rtemData ->
////                    messages.addAll(ElectricityMessageGenerator.createAllElectricityMessages(rtemData, filename)));
////        }
////
////        return messages;
////    }
//
//    /**
//     * 从文件名解析时间戳（格式：yyyyMMddHHmmss）
//     */
//    private String parseDateTimeFromFilename(String filename) {
//        // 实现与之前相同，可以使用PHDataUpdater中的方法
//        return phDataUpdater.parseDateTimeFromFilename(filename);
//    }
//
//    /**
//     * 根据文件名中的时间戳比较文件顺序
//     */
//    private int compareFileByDateTime(File f1, File f2) {
//        String time1 = parseDateTimeFromFilename(f1.getName());
//        String time2 = parseDateTimeFromFilename(f2.getName());
//        if (time1 == null || time2 == null) {
//            return f1.getName().compareTo(f2.getName());
//        }
//        return time1.compareTo(time2);
//    }
//}