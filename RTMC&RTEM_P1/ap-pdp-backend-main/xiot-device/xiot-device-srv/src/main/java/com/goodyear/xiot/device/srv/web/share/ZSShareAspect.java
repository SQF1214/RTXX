//package com.goodyear.xiot.device.srv.web.share;
//
//import com.goodyear.xiot.base.dto.R;
//import lombok.extern.slf4j.Slf4j;
//import org.aspectj.lang.JoinPoint;
//import org.aspectj.lang.annotation.AfterReturning;
//import org.aspectj.lang.annotation.AfterThrowing;
//import org.aspectj.lang.annotation.Aspect;
//import org.aspectj.lang.annotation.Pointcut;
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.stereotype.Component;
//
//import javax.annotation.Resource;
//import java.time.Duration;
//import java.util.Calendar;
//import java.util.Date;
//
///**
// * 记录请求的成功和失败次数
// * @author 余卫青
// * @version 1.0.0
// * @date 2023/12/6 17:20
// **/
//@Aspect
//@Component
//@Slf4j
//public class ZSShareAspect {
//
//    @Resource(name = "redisStringTemplate")
//    private RedisTemplate<String, String> redisTemplate;
//
//    @Pointcut("execution(* com.goodyear.xiot.device.srv.web.share.ZSShareController.*(..))")
//    public void shareAscept() {
//    }
//
//    /**
//     * 处理完请求后执行
//     *
//     * @param joinPoint 切点
//     */
//    @AfterReturning(pointcut = "shareAscept()", returning = "jsonResult")
//    public void doAfterReturning(JoinPoint joinPoint, Object jsonResult) {
//        if (jsonResult instanceof R) {
//            R<Object> result = (R<Object>) jsonResult;
//            if (result.getCode().equals(R.SUCCESS)) {
//                handleCount("shareSuccess");
//            } else {
//                handleCount("shareFail");
//            }
//        } else {
//            log.warn("共享接口调用统计异常。。。");
//        }
//    }
//
//    /**
//     * 拦截异常操作
//     *
//     * @param joinPoint 切点
//     * @param e         异常
//     */
//    @AfterThrowing(value = "shareAscept()", throwing = "e")
//    public void doAfterThrowing(JoinPoint joinPoint, Exception e) {
//        handleCount("shareFail");
//    }
//
//    private void handleCount(String redisKey) {
//        Calendar earlyMoning = Calendar.getInstance();
//        earlyMoning.setTime(new Date());
//        earlyMoning.add(Calendar.DAY_OF_YEAR, 1);
//        earlyMoning.set(Calendar.HOUR_OF_DAY, 0);
//        earlyMoning.set(Calendar.MINUTE, 0);
//        earlyMoning.set(Calendar.SECOND, 0);
//        earlyMoning.set(Calendar.MILLISECOND, 0);
//        //获取当前时间距离明天凌晨的秒数
//        long diff = (earlyMoning.getTimeInMillis() - System.currentTimeMillis()) / 1000;
//        String successCount = redisTemplate.opsForValue().get(redisKey);
//        int count = 0;
//        if (successCount != null) {
//            count = Integer.parseInt(successCount);
//        }
//        count++;
//        redisTemplate.opsForValue().set(redisKey, count + "", Duration.ofSeconds(diff));
//    }
//
//
//}
