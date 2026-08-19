package com.goodyear.xiot.device.srv.util;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.TimeInterval;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/5/6 15:03
 * measureSumPerf方法 ：计算不同类型函数体的多次（默认是5次）调用的最短时间
 * calculateTime方法：只计算指定函数调用一次的时间
 **/
@Slf4j
public class TimeUtil {

    public static long measureSumPerf(Runnable runnable) {
        final TimeInterval timer = DateUtil.timer();
        long fastest = Long.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            timer.start();
            runnable.run();
            long duration = timer.intervalRestart();
            log.info("duration ={}", duration);
            if (duration < fastest) fastest = duration;
        }
        return fastest;
    }

    public static <T> long measureSumPerf(Consumer<T> consumer, T n) {
        final TimeInterval timer = DateUtil.timer();
        long fastest = Long.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            timer.start();
            consumer.accept(n);
            long duration = timer.intervalRestart();
            log.info("duration ={}", duration);
            if (duration < fastest) fastest = duration;
        }
        return fastest;
    }

    public static <T, R> long measureSumPerf(Function<T, R> function, T arg) {
        final TimeInterval timer = DateUtil.timer();
        long fastest = Long.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            timer.start();
            R result = function.apply(arg);
            long duration = timer.intervalRestart();
            log.info("result ={},duration ={}", result, duration);
            if (duration < fastest) fastest = duration;
        }
        return fastest;
    }

    public static <T> long calculateTime(Consumer<T> consumer, T n) {
        final TimeInterval timer = DateUtil.timer();
        timer.start();
        consumer.accept(n);
        long duration = timer.intervalRestart();
        log.info("duration ={},size={}", duration, n instanceof Collection ? ((Collection) n).size() : 0);
        return duration;
    }


}
