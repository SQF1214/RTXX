package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevServiceLogServiceImplTest {

    @Mock
    private XiotDevServiceLogMapper xiotDevServiceLogMapper;

    @Mock
    private ProdUtils prodUtils;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @InjectMocks
    private XiotDevServiceLogServiceImpl xiotDevServiceLogService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        XiotDevServiceLogServiceImpl service = new XiotDevServiceLogServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        XiotDevServiceLogServiceImpl service = new XiotDevServiceLogServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof XiotDevServiceLogServiceImpl);
    }
}