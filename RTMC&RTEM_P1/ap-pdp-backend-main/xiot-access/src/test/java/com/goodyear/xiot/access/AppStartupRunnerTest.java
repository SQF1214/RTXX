package com.goodyear.xiot.access;

import com.goodyear.xiot.access.csv.S3Service;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.boot.ApplicationArguments;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AppStartupRunnerTest {

    @InjectMocks
    private AppStartupRunner appStartupRunner;

    @Mock
    private ReadCsvSendKafka readCsvSendKafka;

    @Mock
    private ApplicationArguments applicationArguments;

    // 使用反射设置私有字段的值
    private void setPrivateField(String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = AppStartupRunner.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(appStartupRunner, value);
    }

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        
        // 设置默认值以避免NumberFormatException
        setPrivateField("periodELCM", "300");
        setPrivateField("periodRTEM", "600");
        setPrivateField("periodEXT3", "900");
        setPrivateField("periodRTMC", "60");
        setPrivateField("periodPLC", "60");
        setPrivateField("periodVIB", "300");
        setPrivateField("unit", TimeUnit.SECONDS);
    }

    @Test
    void testAppStartupRunnerCreation() {
        assertNotNull(appStartupRunner);
        assertNotNull(readCsvSendKafka);
    }

    @Test
    void testRunMethodShouldNotThrowException() {
        // Arrange
        // We're mocking the ReadCsvSendKafka to avoid actual execution
        doNothing().when(readCsvSendKafka).postElcmPropertyDataBatch();
        doNothing().when(readCsvSendKafka).postRtemPropertyDataBatch();
        doNothing().when(readCsvSendKafka).postExt3PropertyDataBatchNew();
        doNothing().when(readCsvSendKafka).postExtRTMC();
        doNothing().when(readCsvSendKafka).postPlc();
        doNothing().when(readCsvSendKafka).postExtVIB();

        // Act & Assert
        assertDoesNotThrow(() -> {
            appStartupRunner.run(applicationArguments);
        });

        // Give some time for scheduled tasks to potentially start
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void testRunMethodHandlesExceptionsInElcmTask() {
        // Arrange
        doThrow(new RuntimeException("Test exception"))
                .when(readCsvSendKafka).postElcmPropertyDataBatch();

        // Act & Assert
        assertDoesNotThrow(() -> {
            appStartupRunner.run(applicationArguments);
        });

        // Give some time for scheduled tasks to potentially start
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void testRunMethodHandlesExceptionsInRtemTask() {
        // Arrange
        doThrow(new RuntimeException("Test exception"))
                .when(readCsvSendKafka).postRtemPropertyDataBatch();

        // Act & Assert
        assertDoesNotThrow(() -> {
            appStartupRunner.run(applicationArguments);
        });

        // Give some time for scheduled tasks to potentially start
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void testRunMethodHandlesExceptionsInExt3Task() {
        // Arrange
        doThrow(new RuntimeException("Test exception"))
                .when(readCsvSendKafka).postExt3PropertyDataBatchNew();

        // Act & Assert
        assertDoesNotThrow(() -> {
            appStartupRunner.run(applicationArguments);
        });

        // Give some time for scheduled tasks to potentially start
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void testRunMethodHandlesExceptionsInRtmcTask() {
        // Arrange
        doThrow(new RuntimeException("Test exception"))
                .when(readCsvSendKafka).postExtRTMC();

        // Act & Assert
        assertDoesNotThrow(() -> {
            appStartupRunner.run(applicationArguments);
        });

        // Give some time for scheduled tasks to potentially start
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void testRunMethodHandlesExceptionsInPlcTask() {
        // Arrange
        doThrow(new RuntimeException("Test exception"))
                .when(readCsvSendKafka).postPlc();

        // Act & Assert
        assertDoesNotThrow(() -> {
            appStartupRunner.run(applicationArguments);
        });

        // Give some time for scheduled tasks to potentially start
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void testRunMethodHandlesExceptionsInVibTask() {
        // Arrange
        doThrow(new RuntimeException("Test exception"))
                .when(readCsvSendKafka).postExtVIB();

        // Act & Assert
        assertDoesNotThrow(() -> {
            appStartupRunner.run(applicationArguments);
        });

        // Give some time for scheduled tasks to potentially start
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}