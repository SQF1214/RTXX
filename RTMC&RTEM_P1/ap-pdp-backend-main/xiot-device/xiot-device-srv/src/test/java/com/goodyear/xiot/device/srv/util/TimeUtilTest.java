package com.goodyear.xiot.device.srv.util;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class TimeUtilTest {

    @Test
    void testMeasureSumPerfWithRunnable() {
        // Given
        Runnable runnable = () -> {
            try {
                Thread.sleep(10); // Sleep for 10ms
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        // When
        long duration = TimeUtil.measureSumPerf(runnable);

        // Then
        assertTrue(duration >= 0);
    }

    @Test
    void testMeasureSumPerfWithConsumer() {
        // Given
        Consumer<List<Integer>> consumer = list -> {
            for (int i = 0; i < 1000; i++) {
                list.add(i);
            }
        };
        List<Integer> testList = new ArrayList<>();

        // When
        long duration = TimeUtil.measureSumPerf(consumer, testList);

        // Then
        assertTrue(duration >= 0);
    }

    @Test
    void testMeasureSumPerfWithFunction() {
        // Given
        Function<Integer, Integer> function = x -> x * 2;
        Integer input = 5;

        // When
        long duration = TimeUtil.measureSumPerf(function, input);

        // Then
        assertTrue(duration >= 0);
    }

    @Test
    void testCalculateTime() {
        // Given
        Consumer<List<Integer>> consumer = list -> {
            for (int i = 0; i < 100; i++) {
                list.add(i);
            }
        };
        List<Integer> testList = new ArrayList<>();

        // When
        long duration = TimeUtil.calculateTime(consumer, testList);

        // Then
        assertTrue(duration >= 0);
        assertEquals(100, testList.size());
    }
}