package com.goodyear.xiot.device.srv.config.rpc;

import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.config.websocket.WebSocketServer;
import com.goodyear.xiot.device.srv.config.websocket.WebSocketUtil;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper;
import com.goodyear.xiot.device.srv.service.XiotDevServiceLogService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallMessage;
import com.goodyear.xiot.device.api.exception.DevErrorCodeEnum;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevServiceLogHeartDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevCtrlDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.config.websocket.WebSocketServer;
import com.goodyear.xiot.device.srv.config.websocket.WebSocketUtil;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper;
import com.goodyear.xiot.device.srv.service.XiotDevServiceLogService;
import com.goodyear.xiot.device.srv.util.FutureUtil;
import com.goodyear.xiot.device.srv.util.ServiceLogUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.context.request.async.DeferredResult;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * 〈功能概述〉<br>
 * 实现基于队列的RPC 抽象类
 *
 * @className: RpcSupport
 * @package: com.goodyear.xiot.device.srv.config.rpc
 * @author: fred
 * @date: 2021/12/22 1431
 */
@Slf4j
public abstract class AbstractQueueRpcSupport<T extends XiotDevCtrlDto> {

    private final ConcurrentHashMap<String, CompletableFuture<T>> awaitMap
            = new ConcurrentHashMap<>();
    private final ExecutorService listener = new ThreadPoolExecutor(1, 1, 1, TimeUnit.SECONDS, new ArrayBlockingQueue<>(1), ThreadUtil.createThreadFactory("queue-rpc"));
    //监听间隔，默认100毫秒
    protected Integer interval;
    @Resource
    private XiotDevServiceLogService serviceLogService;
    @Resource
    private XiotDevServiceLogMapper logMapper;

    protected AbstractQueueRpcSupport(Integer interval) {
        this.interval = interval;
    }


    /**
     * 初始化方法
     */
    abstract void queueInit();

    /**
     * 读取消息
     *
     * @return
     */
    abstract List<T> poll();

    /**
     * 发送消息
     *
     * @param message
     */
    abstract void put(Message message);

    static volatile boolean isInit = false;

    @PostConstruct
    public void construct() {
        //初始化awaitMap 防止应用重启，有服务一直被挂住
        if (!isInit) {
            List<XiotDevServiceLogHeartDto> serviceLogs = logMapper.getAll(Wrappers.<XiotDevServiceLog>lambdaQuery().eq(XiotDevServiceLog::getType, DeviceConstant.SERVICE_LOG_NOT_COMPLETE_TYPE));
            for (XiotDevServiceLogHeartDto serviceLog : serviceLogs) {
                ServiceCallMessage message = new ServiceCallMessage();
                message.setServiceId(serviceLog.getServiceSign());
                message.setParams(JSON.parseObject(serviceLog.getInputData()));
                message.setTenantId(serviceLog.getTenantId() + "");
                message.setMessageId(serviceLog.getTraceId());
                message.setProductNo(serviceLog.getProdNo());
                message.setDeviceNo(serviceLog.getDevNo());
                CompletableFuture<T> future = new CompletableFuture<>();
                awaitMap.put(serviceLog.getTraceId(), future);
                DevServiceNoticeObj<T> noticeObj = new DevServiceNoticeObj<>();
                noticeObj.setServiceType(DevServiceNoticeObj.ASYNC_SERVICE_CALL);
                if (serviceLog.getHeart() != null && serviceLog.getHeart() > 60)
                    noticeObj.setTimeout(serviceLog.getHeart());
                getCompletableFuture(message, noticeObj, noticeObj.getTimeout(), future, serviceLog.getCreateBy());
            }
            isInit = true;
        }
    }

    public void init() {
        queueInit();
        listener.submit(() -> {
            while (true) {
                if (isInit) {
                    List<T> msgList = poll();
                    if (CollectionUtils.isNotEmpty(msgList)) {
                        for (T message : msgList) {
                            Optional.ofNullable(message.getMessageId()).ifPresent(msgId -> {
                                if (awaitMap.containsKey(msgId)) {
                                    awaitMap.get(msgId).complete(message);
                                }
                            });
                        }
                    }
                }
            }
        });
    }

    private CompletableFuture<T> doCall(Message message, DevServiceNoticeObj<T> noticeObj, long timeout, Consumer<Message> consumer) {
        noticeObj.setTraceId(message.getMessageId());
        //发送消息
        put(message);
        Optional.ofNullable(consumer).ifPresent(e -> e.accept(message));
        CompletableFuture<T> completableFuture = new CompletableFuture<>();
        awaitMap.put(message.getMessageId(), completableFuture);
        //服务调用记录
        getCompletableFuture(message, noticeObj, timeout, completableFuture, BizContext.getUserId());
        return completableFuture;
    }

    private void getCompletableFuture(Message message, DevServiceNoticeObj<T> noticeObj, long timeout, CompletableFuture<T> completableFuture, Long userId) {
        Class<T> genericType = (Class<T>) ((ParameterizedType) getClass().getGenericSuperclass()).getActualTypeArguments()[0];
        FutureUtil.within(completableFuture, timeout, TimeUnit.SECONDS)
                .thenAcceptAsync(value -> {
                    BizContext.setTenantId(Long.parseLong(message.getTenantId()));
                    BizContext.setUserId(userId);
                    noticeObj.successNotice(value);
                    //服务记录数据存到表中
                    if ((genericType == XiotDevSrvCallReplyDto.class && Message.Type.MODEL_SERVICE_CALL_REPLY.name().equals(value.getType()))) {
                        XiotDevSrvCallReplyDto replyDto = (XiotDevSrvCallReplyDto) value;
                        //判断返回的content里面是否携带code字段，判断调用成功还是失败
                        Map<String, Object> content = replyDto.getContent();
                        if (content != null && content.containsKey("code") && Integer.parseInt(content.get("code").toString()) != 200) {
                            failCallback(message, content.get("msg").toString(), noticeObj);
                        }
                        serviceLogService.successRecord(replyDto);
                    }
                    //成功之后删除CompletableFuture
                    awaitMap.remove(message.getMessageId());

                })
                .exceptionally(ex -> {
                    BizContext.setTenantId(Long.parseLong(message.getTenantId()));
                    BizContext.setUserId(userId);
                    String failResp = "服务调用失败，其他异常";
                    log.error(ex.toString());

                    if (ex instanceof CompletionException) {
                        CompletionException completionException = (CompletionException) ex;
                        if (completionException.getCause() instanceof TimeoutException) {
                            failResp = "服务调用超时";
                        }
                    } else if (ex instanceof InterruptedException) {
                        failResp = "服务调用被打断";
                    } else if (ex instanceof ExecutionException) {
                        failResp = "服务调用异常";
                    }
                    failCallback(message, failResp, noticeObj);
                    //失败也删除CompletableFuture
                    awaitMap.remove(message.getMessageId());
                    log.warn("【服务调用失败】:{}", failResp);

                    return null;
                });
    }

    private void failCallback(Message message, String failResp, DevServiceNoticeObj<T> noticeObj) {
        noticeObj.failNotice(failResp);
        if (message instanceof ServiceCallMessage) {
            ServiceCallMessage callMessage = (ServiceCallMessage) message;
            serviceLogService.failRecord(callMessage, failResp);
        }
    }

    /**
     * @param message   消息
     * @param noticeObj 通知对象
     * @param consumer  发送完消息之后的回调
     * @return
     */
    public CompletableFuture<T> doCall(Message message, DevServiceNoticeObj<T> noticeObj, Consumer<Message> consumer) {
        String messageId = ServiceLogUtil.getMessageId();
        message.setMessageId(messageId);
        //同步设置10秒超时
        if (DevServiceNoticeObj.SYNC_SERVICE_CALL == noticeObj.getServiceType()) {
            return doCall(message, noticeObj, 10, consumer);
            //异步设置30分钟超时
        } else if (DevServiceNoticeObj.ASYNC_SERVICE_CALL == noticeObj.getServiceType()) {
            Optional.ofNullable(noticeObj.getStringResult()).ifPresent(e -> e.setResult(new R<>(messageId, "消息发送成功")));
            return doCall(message, noticeObj, noticeObj.getTimeout(), consumer);
        }
        throw new BusinessException(DevErrorCodeEnum.WRONG_SERVICE_TYPE);
    }


    @Data
    public static class DevServiceNoticeObj<T extends XiotDevCtrlDto> {
        //同步调用
        public static final int SYNC_SERVICE_CALL = 0;
        //异步调用
        public static final int ASYNC_SERVICE_CALL = 1;
        // 构造简单的专用线程工厂
        private static ThreadFactory noticeTheadFactory = new ThreadFactory() {
            private final String threadName = "DevServiceNoticeThread";
            // 方便统计线程数量
            private final AtomicInteger threadNumber = new AtomicInteger(1);

            @Override
            public Thread newThread(Runnable r) {
                Thread thread = new Thread(r);
                thread.setName(threadName + "-" + threadNumber.getAndIncrement());
                return thread;
            }
        };
        private static ThreadPoolExecutor noticeThreadPoolExecutor = new ThreadPoolExecutor(
                5,
                10,
                10L,
                TimeUnit.SECONDS,
                new LinkedBlockingDeque<>(100),
                noticeTheadFactory,
                new ThreadPoolExecutor.AbortPolicy()
        );
        private DeferredResult<R<T>> deferredResult;
        private DeferredResult<R<String>> stringResult;
        //成功回调
        private Consumer<T> successCall;
        //Consumer<T> failCall;
        private String traceId;
        private String callBackUrl;
        private String userId;
        //0同步 1异步
        private Integer serviceType;
        //默认超时时间30分钟
        private Long timeout = 1800L;

        public void failNotice(String failResp) {
            Optional.ofNullable(deferredResult).ifPresent(e -> e.setErrorResult(new R<>(R.FAIL, failResp, null)));
        }

        public void successNotice(T result) {
            if (DevServiceNoticeObj.SYNC_SERVICE_CALL == serviceType) {
                Optional.ofNullable(deferredResult).ifPresent(e -> {
                    log.info("同步通知");
                    e.setResult(new R<>(result));
                });

            } else if (DevServiceNoticeObj.ASYNC_SERVICE_CALL == serviceType) {
                log.info("异步通知");
                if (!StringUtil.isEmpty(callBackUrl)) {
                    log.info("回调通知:" + callBackUrl);
                    noticeThreadPoolExecutor.submit(() -> {
                        log.info("线程: " + Thread.currentThread().getName() + "开始处理请求");
                        String response = HttpUtil.post(callBackUrl, JSON.toJSONString(result));
                        log.info("返回结果:" + response);
                    });
                } else {
                    Optional.ofNullable(userId).ifPresent(e -> {
                        try {
                            log.info("webSocket通知");
                            WebSocketServer.sendInfo(WebSocketUtil.serviceAllBackMsgWithInfo(JSON.toJSONString(result)), userId);
                        } catch (IOException ex) {
                            log.info("webSocket通知失败:" + ex.getLocalizedMessage());

                        }
                    });
                }
            } else {
                throw new BusinessException(DevErrorCodeEnum.WRONG_SERVICE_TYPE);
            }
            Optional.ofNullable(successCall).ifPresent(e -> e.accept(result));
        }

    }

}
