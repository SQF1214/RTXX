package com.goodyear.xiot.access;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Component
public class AppStartupRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AppStartupRunner.class);

    @Autowired // NOSONAR // NOSONAR
    private ReadCsvSendKafka readCsvSendKafka;
    @Value("${gty.period.ELCM}")
    private String periodELCM;
    @Value("${gty.period.RTEM}")
    private String periodRTEM;
    @Value("${gty.period.EXT3}")
    private String periodEXT3;
    @Value("${gty.period.RTMC}")
    private String periodRTMC;
    @Value("${gty.period.PLC}")
    private String periodPLC;
    @Value("${gty.period.VIB}")
    private String periodVIB;
    @Value("${gty.unit}")
    private TimeUnit unit;
    @Override
    public void run(ApplicationArguments args) {
        log.info("应用程序启动器在 {} 启动", LocalDateTime.now());
        // ELCM 数据定时器（例如，每 5 分钟）
        Executors.newSingleThreadScheduledExecutor().scheduleWithFixedDelay(() -> {
            try {
                log.info("ELCM 数据处理开始于 {}", LocalDateTime.now());
                //readCsvSendKafka.postElcmPropertyData(); // ELCM 的新方法
                long startTime = System.currentTimeMillis();
                readCsvSendKafka.postElcmPropertyDataBatch(); // ELCM 的新方法
                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;
                log.info("ELCM 数据处理完成于 {}，总耗时：{} 毫秒", LocalDateTime.now(), duration);
            } catch (Exception e) {
                log.error("ELCM 数据处理期间出错: {}", e.getMessage(), e);
            }
        }, 0, Long.parseLong(periodELCM), unit);
        // ELCM 数据定时器（例如，每 5 分钟）
        Executors.newSingleThreadScheduledExecutor().scheduleWithFixedDelay(() -> {
            try {
                log.info("VIB 数据处理开始于 {}", LocalDateTime.now());
                //readCsvSendKafka.postElcmPropertyData(); // ELCM 的新方法
                long startTime = System.currentTimeMillis();
                readCsvSendKafka.postExtVIB(); // ELCM 的新方法
                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;
                log.info("VIB 数据处理完成于 {}，总耗时：{} 毫秒", LocalDateTime.now(), duration);
            } catch (Exception e) {
                log.error("VIB 数据处理期间出错: {}", e.getMessage(), e);
            }
        }, 0, Long.parseLong(periodVIB), unit);
        // RTEM 数据定时器（例如，每 10 分钟）
        Executors.newSingleThreadScheduledExecutor().scheduleWithFixedDelay(() -> {
            try {
                log.info("RTEM 数据处理开始于 {}", LocalDateTime.now());
                //  readCsvSendKafka.postRtemPropertyData(); // RTEM 的新方法
                long startTime = System.currentTimeMillis();
                readCsvSendKafka.postRtemPropertyDataBatch(); // RTEM 的新方法
                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;
                log.info("RTEM 数据处理完成于 {}，总耗时：{} 毫秒", LocalDateTime.now(), duration);
            } catch (Exception e) {
                log.error("RTEM 数据处理期间出错: {}", e.getMessage(), e);
            }
        }, 0, Long.parseLong(periodRTEM), unit);

        // EXT3 数据定时器（例如，每 15 分钟）
        Executors.newSingleThreadScheduledExecutor().scheduleWithFixedDelay(() -> {
            try {
                log.info("EXT3 数据处理开始于 {}", LocalDateTime.now());
                // readCsvSendKafka.postExt3PropertyDataBatch(); // EXT3 的新方法
                long startTime = System.currentTimeMillis();
                readCsvSendKafka.postExt3PropertyDataBatchNew();
                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;
                log.info("EXT3 数据处理完成于 {}，总耗时：{} 毫秒", LocalDateTime.now(),  duration);
            } catch (Exception e) {
                log.error("EXT3 数据处理期间出错: {}", e.getMessage(), e);
            }
        }, 0, Long.parseLong(periodEXT3),unit);

        // RTMC数据定时器（例如，每 15 分钟）
        Executors.newSingleThreadScheduledExecutor().scheduleWithFixedDelay(() -> {
            try {
                log.info("RTMC 数据处理开始于 {}", LocalDateTime.now());
                long startTime = System.currentTimeMillis();
                readCsvSendKafka.postExtRTMC();
                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;
                log.info("RTMC 数据处理完成于 {}，总耗时：{} 毫秒", LocalDateTime.now(),  duration);
            } catch (Exception e) {
                log.error("RTMC 数据处理期间出错: {}", e.getMessage(), e);
            }
        }, 0, Long.parseLong(periodRTMC),unit);


        Executors.newSingleThreadScheduledExecutor().scheduleWithFixedDelay(() -> {
            try {
                log.info("batchoff 数据处理开始于 {}", LocalDateTime.now());
                long startTime = System.currentTimeMillis();
                readCsvSendKafka.postPlc();
                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;
                log.info("batchoff 数据处理完成于 {}，总耗时：{} 毫秒", LocalDateTime.now(),  duration);
            } catch (Exception e) {
                log.error("batchoff 数据处理期间出错: {}", e.getMessage(), e);
            }
        }, 0, Long.parseLong(periodPLC),unit);
    }
}