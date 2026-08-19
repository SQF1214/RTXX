package com.goodyear.xiot.device.srv.store.rtdata;

import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.store.metadata.RedisMetaDataServiceImpl;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.util.*;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class RedisRtDataServiceImplTest {

    @Mock
    private RedisUtil redisUtil;

    @Mock
    private XiotDevDeviceService deviceService;

    @Mock
    private RedisMetaDataServiceImpl metaDataService;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private RedisSerializer<Object> redisSerializer;

    @InjectMocks
    private RedisRtDataServiceImpl redisRtDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisUtil.valueSerializer()).thenReturn(redisSerializer);
    }

    @Test
    void testUpdateRtData() {
        // Given
        List<XiotDevPropertyDto> dataList = new ArrayList<>();
        XiotDevPropertyDto propertyDto = new XiotDevPropertyDto();
        propertyDto.setTenantId("tenant1");
        propertyDto.setProductNo("product1");
        propertyDto.setDeviceNo("device1");
        propertyDto.setTimestamp(System.currentTimeMillis());
        
        Map<String, Object> properties = new HashMap<>();
        properties.put("key1", "value1");
        propertyDto.setProperties(properties);
        
        dataList.add(propertyDto);
        
        JSONObject shadowData = new JSONObject();
        JSONObject state = new JSONObject();
        JSONObject reported = new JSONObject();
        JSONObject metadata = new JSONObject();
        JSONObject metaReported = new JSONObject();
        
        state.put("reported", reported);
        metadata.put("reported", metaReported);
        shadowData.put("state", state);
        shadowData.put("metadata", metadata);
        
        when(deviceService.getShadow(anyString(), anyString(), anyString())).thenReturn(shadowData);
        when(redisSerializer.serialize(any())).thenReturn("serialized_data".getBytes());

        // When
        redisRtDataService.updateRtData(dataList);

        // Then
        verify(deviceService, times(1)).getShadow(anyString(), anyString(), anyString());
        verify(redisUtil, times(1)).batchSet(anyList());
    }

    @Test
    void testUpdateHeartData() {
        // Given
        List<XiotDevPropertyDto> dataList = new ArrayList<>();
        XiotDevPropertyDto propertyDto = new XiotDevPropertyDto();
        propertyDto.setTenantId("tenant1");
        propertyDto.setDeviceNo("device1");
        propertyDto.setTimestamp(System.currentTimeMillis());
        dataList.add(propertyDto);

        when(valueOperations.get(anyString())).thenReturn("0");

        // When
        redisRtDataService.updateHeartData(dataList);

        // Then
        verify(redisUtil, times(1)).batchSet(anyList());
    }
}