package com.goodyear.xiot.device.srv.util;

import java.util.concurrent.*;
import java.util.function.Function;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/3/7 16:18
 **/
public class FutureUtil {
    private static final ScheduledThreadPoolExecutor DELAYER;

    private FutureUtil() {
        throw new IllegalStateException("该类禁止实例化");
    }

    static {
        //当多个设备下发服务时,需要多个线程
        DELAYER = new ScheduledThreadPoolExecutor(
                20, r -> {
            Thread t = new Thread(r);
            t.setDaemon(true);
            t.setName("设备服务-超时判断-线程池");
            return t;
        });
        DELAYER.setRemoveOnCancelPolicy(true);
    }

    public static <T> CompletableFuture<T> within(CompletableFuture<T> future, long timeout, TimeUnit unit) {
        final CompletableFuture<T> timeoutFuture = timeoutAfter(timeout, unit);
        // 哪个先完成 就apply哪一个结果 这是一个关键的API
        return future.applyToEither(timeoutFuture, Function.identity());
    }

    public static <T> CompletableFuture<T> timeoutAfter(long timeout, TimeUnit unit) {
        CompletableFuture<T> result = new CompletableFuture<>();
        // timeout 时间后 抛出TimeoutException 类似于sentinel / watcher
        DELAYER.schedule(() -> result.completeExceptionally(new TimeoutException()), timeout, unit);
        return result;
    }
}
