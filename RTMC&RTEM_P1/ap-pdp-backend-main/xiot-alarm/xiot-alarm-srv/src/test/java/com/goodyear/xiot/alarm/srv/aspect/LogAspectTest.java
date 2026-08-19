package com.goodyear.xiot.alarm.srv.aspect;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

import static org.mockito.Mockito.*;

class LogAspectTest {

    @InjectMocks
    private LogAspect logAspect;

    @Mock
    private JoinPoint joinPoint;

    @Mock
    private Signature signature;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testDoBeforeAdvice() {
        // 准备测试数据
        Object[] args = {"testArg1", "testArg2"};
        when(joinPoint.getArgs()).thenReturn(args);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getDeclaringTypeName()).thenReturn("TestController");
        when(signature.getName()).thenReturn("testMethod");

        // 执行测试
        logAspect.doBeforeAdvice(joinPoint);

        // 验证结果
        verify(joinPoint, times(1)).getArgs();
        verify(joinPoint, times(1)).getSignature();
        verify(signature, times(1)).getDeclaringTypeName();
        verify(signature, times(1)).getName();
    }

    @Test
    void testDoAfterReturningAdvice() {
        // 准备测试数据
        Object returnValue = "testReturn";
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getDeclaringTypeName()).thenReturn("TestController");
        when(signature.getName()).thenReturn("testMethod");

        // 执行测试
        logAspect.doAfterReturningAdvice(joinPoint, returnValue);

        // 验证结果
        verify(joinPoint, times(1)).getSignature();
        verify(signature, times(1)).getDeclaringTypeName();
        verify(signature, times(1)).getName();
    }

    @Test
    void testLogRequestPointcut() {
        // 测试切点方法是否存在
        logAspect.logRequestPointcut();
        // 不抛出异常即为成功
        assert true;
    }

    @Test
    void testLogResponsePointcut() {
        // 测试切点方法是否存在
        logAspect.logResponsePointcut();
        // 不抛出异常即为成功
        assert true;
    }
}