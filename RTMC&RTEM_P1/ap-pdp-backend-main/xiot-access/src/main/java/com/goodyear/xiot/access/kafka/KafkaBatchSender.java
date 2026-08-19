package com.goodyear.xiot.access.kafka;

import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.util.concurrent.ListenableFuture;
import org.springframework.util.concurrent.ListenableFutureCallback;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
public class KafkaBatchSender {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;
    private final long sendTimeoutMs;

    // 默认构造函数，设置超时时间为5秒
    public KafkaBatchSender(KafkaTemplate<String, String> kafkaTemplate, String topic) {
        this(kafkaTemplate, topic, 5000);
    }

    public KafkaBatchSender(KafkaTemplate<String, String> kafkaTemplate, String topic, long sendTimeoutMs) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.sendTimeoutMs = sendTimeoutMs;
    }

    /**
     * 改进的批量发送方法 - 更高效且安全的批量发送
     * @param messages 消息列表
     * @return 发送成功的消息数量
     */
    public int sendBatch(List<PropertyPostMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return 0;
        }

        // 使用CompletableFuture来并行处理发送
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        int[] successCount = {0};

        for (PropertyPostMessage message : messages) {
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                try {
                    String jsonMsg = JSONUtil.toJsonStr(message);
                    ListenableFuture<SendResult<String, String>> kafkaFuture = kafkaTemplate.send(topic, jsonMsg);

                    // 添加回调处理
                    kafkaFuture.addCallback(new ListenableFutureCallback<SendResult<String, String>>() {
                        @Override
                        public void onSuccess(SendResult<String, String> result) {
                            synchronized (successCount) {
                                successCount[0]++;
                            }
                            log.debug("成功发送消息到topic {}: {}", topic, message);
                        }

                        @Override
                        public void onFailure(Throwable ex) {
                            log.error("发送消息到topic {}失败: {}", topic, message, ex);
                        }
                    });

                    // 带超时的等待
                    kafkaFuture.get(sendTimeoutMs, TimeUnit.MILLISECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.error("发送消息到topic {}被中断: {}", topic, message, e);
                } catch (ExecutionException | TimeoutException e) {
                    log.error("发送消息到topic {}失败: {}", topic, message, e);
                }
            });

            futures.add(future);
        }

        // 等待所有发送完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        return successCount[0];
    }

    /**
     * 高性能批量发送 - 使用Kafka的批量发送特性
     * @param messages 消息列表
     * @return 发送成功的消息数量
     */
//    public int sendBatchHighPerformance(List<PropertyPostMessage> messages) {
//        if (messages == null || messages.isEmpty()) {
//            return 0;
//        }
//
//        int[] successCount = {0};
//        List<CompletableFuture<Void>> futures = messages.stream()
//                .map(message -> CompletableFuture.runAsync(() -> {
//                    try {
//                        String jsonMsg = JSONUtil.toJsonStr(message);
//                        kafkaTemplate.send(topic, jsonMsg).addCallback(
//                                result -> {
//                                    synchronized (successCount) {
//                                        successCount[0]++;
//                                    }
//                                    log.debug("成功发送消息到topic {}: {}", topic, message);
//                                },
//                                ex -> log.error("发送消息到topic {}失败: {}", topic, message, ex)
//                        );
//                    } catch (Exception e) {
//                        log.error("处理消息到topic {}失败: {}", topic, message, e);
//                    }
//                }))
//                .collect(Collectors.toList());
//
//        // 等待所有发送任务提交
//        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
//
//        return successCount[0];
//    }
    /**
     * 高性能批量发送 - 利用 Kafka 生产者内置的批处理特性
     * @param messages 消息列表
     * @return 发送成功的消息数量
     */
    public int sendBatchHighPerformance(List<PropertyPostMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            log.warn("尝试发送空或 null 的消息列表。");
            return 0;
        }

        // 使用 AtomicInteger 确保在高并发环境下线程安全地统计成功数量
        AtomicInteger successCount = new AtomicInteger(0);
        // 使用 CountDownLatch 等待此批次中所有消息完成发送（成功或失败）
        CountDownLatch latch = new CountDownLatch(messages.size());

        log.info("开始向主题 {} 发送 {} 条消息的批次", topic, messages.size());

        for (PropertyPostMessage message : messages) {
            try {
                String jsonMsg = JSONUtil.toJsonStr(message);

                // 调用 KafkaTemplate 的异步发送方法
                kafkaTemplate.send(topic, jsonMsg).addCallback(
                        // 成功回调
                        result -> {
                            successCount.incrementAndGet();
                            latch.countDown();
                            // log.debug("成功发送消息到topic {}: offset {}", topic, result.getRecordMetadata().offset());
                        },
                        // 失败回调
                        ex -> {
                            latch.countDown();
                            log.error("发送消息到主题 {} 失败。消息: {}。错误: {}", topic, message, ex.getMessage(), ex);
                        }
                );
            } catch (Exception e) {
                // 捕获序列化等发送前的异常
                latch.countDown();
                log.error("处理消息到主题 {} 失败。消息: {}。错误: {}", topic, message, e.getMessage(), e);
            }
        }

        try {
            // 设置一个总体的等待超时时间，防止因某些消息发送失败而一直阻塞
            // 超时时间可以根据你的业务需求和网络环境调整
            long totalTimeoutMs = sendTimeoutMs * messages.size();
            if (!latch.await(totalTimeoutMs, TimeUnit.MILLISECONDS)) {
                log.error("批次发送超时！在 {} ms 内未能完成所有 {} 条消息的发送。", totalTimeoutMs, messages.size());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // 恢复中断状态
            log.error("等待批次发送完成时被中断。", e);
        }

        int sentSuccessCount = successCount.get();
        log.info("完成向主题 {} 发送 {} 条消息的批次。成功发送: {}", topic, messages.size(), sentSuccessCount);

        return sentSuccessCount;
    }
    /**
     * 异步批量发送消息到Kafka (改进版)
     * @param messages 消息列表
     * @return 所有发送操作的Future列表
     */
    public List<ListenableFuture<SendResult<String, String>>> sendBatchAsync(List<String> messages) {
        return messages.stream()
                .map(message -> {
                    ListenableFuture<SendResult<String, String>> future = kafkaTemplate.send(topic, message);
                    future.addCallback(
                            result -> log.debug("异步发送成功到topic {}: {}", topic, message),
                            ex -> log.error("异步发送失败到topic {}: {}", topic, message, ex)
                    );
                    return future;
                })
                .collect(Collectors.toList());
    }
    /**
     * 高性能批量发送 - 利用 Kafka 生产者内置的批处理特性。
     * 注意：此方法逐条发送消息，但依赖 KafkaProducer 的内部批处理。
     * 调用方代码负责在调用此方法之前，将较大的列表（例如，超过 100,000 条）拆分成更小的批次。
     *
     * @param messages 消息列表，一次最多发送10万条
     * @return 发送成功的消息数量
     */
//    public int sendBatchHighPerformance(List<PropertyPostMessage> messages) {
//        if (messages == null || messages.isEmpty()) {
//            log.warn("尝试发送空或 null 的消息列表。");
//            return 0;
//        }
//
//        // 使用 AtomicInteger 进行线程安全地增加成功计数
//        AtomicInteger successCount = new AtomicInteger(0);
//        // 使用 CountDownLatch 等待此批次中所有消息完成（成功或失败）
//        CountDownLatch latch = new CountDownLatch(messages.size());
//
//        log.info("开始向主题 {} 发送 {} 条消息的批次", topic, messages.size());
//
//        for (PropertyPostMessage message : messages) {
//            try {
//                // 使用 ObjectMapper 进行更健壮的 JSON 序列化
//                String jsonMsg = JSONUtil.toJsonStr(message);
//
//                ListenableFuture<org.springframework.kafka.support.SendResult<String, String>> future =
//                        kafkaTemplate.send(topic, jsonMsg);
//
//                future.addCallback(new ListenableFutureCallback<org.springframework.kafka.support.SendResult<String, String>>() {
//                    @Override
//                    public void onSuccess(org.springframework.kafka.support.SendResult<String, String> result) {
//                        successCount.incrementAndGet();
//                        latch.countDown(); // 成功时递减 latch 计数
//                        // 如果需要，可以记录 debug 日志，避免高并发下日志过多
//                        // log.debug("成功发送消息到topic {}: offset {}", topic, result.getRecordMetadata().offset());
//                    }
//
//                    @Override
//                    public void onFailure(Throwable ex) {
//                        latch.countDown(); // 失败时也递减 latch 计数
//                        log.error("发送消息到主题 {} 失败。消息: {}。错误: {}", topic, message, ex.getMessage(), ex);
//                        // 在此处实现更复杂的错误处理：
//                        // - 记录到特定的错误日志文件
//                        // - 发送到 Kafka 的死信主题（DLT）以便后续重新处理
//                        // - 增加失败指标
//                    }
//                });
//            } catch (Exception e) {
//                latch.countDown(); // 对于任何其他意外错误，也递减 latch
//                log.error("处理主题 {} 消息时发生意外错误。消息: {}。错误: {}", topic, message, e.getMessage(), e);
//            }
//        }
//
//        try {
//            // 等待此批次中所有消息完成发送操作（成功或失败）
//            // 如果不希望无限期等待特大批次，请考虑添加超时
//            latch.await();
//            log.info("完成向主题 {} 发送 {} 条消息的批次。成功发送: {}", messages.size(), topic, successCount.get());
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt(); // 恢复中断状态
//            log.error("等待批次发送完成时被中断。错误: {}", e.getMessage(), e);
//        }
//
//        return successCount.get();
//    }
}