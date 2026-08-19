package com.goodyear.xiot.device.srv.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallMessage;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class XiotDevServiceLogServiceImplImproveCoverageTest {

    @Spy
    @InjectMocks
    private XiotDevServiceLogServiceImpl serviceLogService;

    @Mock
    private XiotDevServiceLogMapper serviceLogMapper;

    @Mock
    private ProdUtils prodUtils;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(serviceLogService, serviceLogMapper);

            // 设置其他依赖
            ReflectionTestUtils.setField(serviceLogService, "prodUtils", prodUtils);
            ReflectionTestUtils.setField(serviceLogService, "redisTemplate", redisTemplate);

            // 设置Redis模板的value operations
            when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testSuccessRecordWithEmptyModelService() {
        // Given
        XiotDevSrvCallReplyDto replyDto = new XiotDevSrvCallReplyDto();
        replyDto.setTenantId("tenant1");
        replyDto.setProductNo("product1");
        replyDto.setMessageId("message1");
        replyDto.setServiceId("service1");

        when(prodUtils.getModelService("tenant1", "product1")).thenReturn(new ArrayList<>());

        // When
        boolean result = serviceLogService.successRecord(replyDto);

        // Then
        assertFalse(result);
        verify(prodUtils, times(1)).getModelService("tenant1", "product1");
    }


    @Test
    void testSuccessRecordWithNonMatchingService() {
        // Given
        XiotDevSrvCallReplyDto replyDto = new XiotDevSrvCallReplyDto();
        replyDto.setTenantId("tenant1");
        replyDto.setProductNo("product1");
        replyDto.setMessageId("message1");
        replyDto.setServiceId("service1");

        List<JSONObject> modelService = new ArrayList<>();
        JSONObject service = new JSONObject();
        service.put(MetaDataConstant.MODEL_METRIC, "service2");
        modelService.add(service);

        when(prodUtils.getModelService("tenant1", "product1")).thenReturn(modelService);

        // When
        boolean result = serviceLogService.successRecord(replyDto);

        // Then
        assertFalse(result);
        verify(prodUtils, times(1)).getModelService("tenant1", "product1");
    }


    @Test
    void testFailRecordWithEmptyModelService() {
        // Given
        ServiceCallMessage callMessage = new ServiceCallMessage();
        callMessage.setTenantId("tenant1");
        callMessage.setProductNo("product1");
        callMessage.setMessageId("message1");
        callMessage.setServiceId("service1");
        String failResp = "fail response";

        when(prodUtils.getModelService("tenant1", "product1")).thenReturn(new ArrayList<>());

        // When
        boolean result = serviceLogService.failRecord(callMessage, failResp);

        // Then
        assertFalse(result);
        verify(prodUtils, times(1)).getModelService("tenant1", "product1");
    }


    @Test
    void testFailRecordWithNonMatchingService() {
        // Given
        ServiceCallMessage callMessage = new ServiceCallMessage();
        callMessage.setTenantId("tenant1");
        callMessage.setProductNo("product1");
        callMessage.setMessageId("message1");
        callMessage.setServiceId("service1");
        String failResp = "fail response";

        List<JSONObject> modelService = new ArrayList<>();
        JSONObject service = new JSONObject();
        service.put(MetaDataConstant.MODEL_METRIC, "service2");
        modelService.add(service);

        when(prodUtils.getModelService("tenant1", "product1")).thenReturn(modelService);

        // When
        boolean result = serviceLogService.failRecord(callMessage, failResp);

        // Then
        assertFalse(result);
        verify(prodUtils, times(1)).getModelService("tenant1", "product1");
    }


}