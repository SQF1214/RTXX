package com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.mqtt;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * @program: xiot_platform
 * @description:
 * @author: hcy
 * @create: 2021-09-03 12:15
 */
@Slf4j
public class RejectHandler implements RejectedExecutionHandler {
    @Override
    public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
            log.error("有任务被丢弃了！！！！！！！！！");
            log.error(r.toString());

    }
}