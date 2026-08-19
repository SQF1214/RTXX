package com.goodyear.xiot.system.srv.aspect;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * @Author: xiaoyang
 * @Date: 2019/3/11 17:27
 */
@Order(1)
@Component
@Aspect
@Slf4j
public class LogAspect {

    @Pointcut("(execution(* com.goodyear.xiot.system.srv.web.rpc.user..*.*(..)) " +
            "|| execution(* com.goodyear.xiot.system.srv.web.rpc.log..*.*(..)) " +
            "|| execution(* com.goodyear.xiot.system.srv.web.frontend.user..*.*(..)))")
    public void logRequestPointcut() {
    }

    @Pointcut("(execution(* com.goodyear.xiot.system.srv.web.rpc.user..*.*(..))" +
            "|| execution(* com.goodyear.xiot.system.srv.web.rpc.log..*.*(..)) " +
            "|| execution(* com.goodyear.xiot.system.srv.web.frontend.user..*.*(..)) " +
            "|| execution(* com.goodyear.xiot.base.controller..*.*(..)))")
    public void logResponsePointcut() {
    }

    @Before("logRequestPointcut()")
    public void doBeforeAdvice(JoinPoint joinPoint) {
        //获取目标方法的参数信息
        Object[] obj = joinPoint.getArgs();
        //通知的签名
        Signature signature = joinPoint.getSignature();
        //因为很多情况下使用上面的方式解析请求数据会报错，所以使用下面这种形式
        log.info(signature.getDeclaringTypeName() + "|" + signature.getName() + "|收到数据：" + JSON.toJSONString(Arrays.toString(obj), SerializerFeature.WriteMapNullValue));
    }

    @AfterReturning(value = "logResponsePointcut()", returning = "keys")
    public void doAfterReturningAdvice(JoinPoint joinPoint, Object keys) {

        //通知的签名
        Signature signature = joinPoint.getSignature();
        log.info(signature.getDeclaringTypeName() + "|" + signature.getName() + "|返回数据：" + JSON.toJSONString(keys, SerializerFeature.WriteMapNullValue));
    }
}
