package com.goodyear.xiot.device.srv.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevicePropDto;
import com.goodyear.xiot.device.api.model.vo.DeviceAddVo;
import com.goodyear.xiot.device.api.model.vo.DeviceUpdateVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevRegion;
import com.goodyear.xiot.device.srv.entity.XiotDevRegionDevice;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionMapper;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevTagRelService;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import com.goodyear.xiot.device.srv.config.rpc.AbstractQueueRpcSupport;
import com.goodyear.xiot.device.srv.service.XiotDevMapModelService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.device.srv.emq.service.MqttUserService;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;
import com.goodyear.xiot.device.srv.web.share.vo.ZHDeviceShareVo;
import com.goodyear.xiot.device.api.model.vo.MapModelVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.context.request.async.DeferredResult;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevDeviceServiceImplAdditionalTest {

    @InjectMocks
    private XiotDevDeviceServiceImpl xiotDevDeviceService;

    @Mock
    private XiotDevDeviceMapper deviceMapper;

    @Mock
    private XiotDevPermsService permsService;
    
    @Mock
    private XiotDevRegionDeviceMapper regionDeviceMapper;
    
    @Mock
    private XiotDevRegionMapper regionMapper;
    
    @Mock
    private XiotDevTagRelService tagRelService;
    
    @Mock
    private IHisDataStoragePolicyUtil policyUtil;
    
    @Mock
    private RedisTemplate<String, String> redisTemplate;
    
    @Mock
    private RedisUtil redisUtil;
    
    @Mock
    private ProdUtils prodUtils;
    
    @Mock
    private AbstractQueueRpcSupport<XiotDevSrvCallReplyDto> srvRpc;
    
    @Mock
    private AbstractQueueRpcSupport<XiotDevPropSetReplyDto> propRpc;
    
    @Mock
    private XiotDevMapModelService mapModelService;
    
    @Mock
    private XiotDevProdService prodService;
    
    @Mock
    private MqttUserService mqttUserService;
    
    @Mock
    private HisDataStorageEngine storageEngine;
    
    @Mock
    private PsMonitorRangeService rangeService;
    
    @Mock
    private XiotDevServiceLogMapper serviceLogMapper;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // Mock the baseMapper to avoid NullPointerException
        try {
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(xiotDevDeviceService, deviceMapper);
            
            // Mock the xiotDevPermsService field
            java.lang.reflect.Field permsServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("xiotDevPermsService");
            permsServiceField.setAccessible(true);
            permsServiceField.set(xiotDevDeviceService, permsService);
            
            // Mock the permsService field
            java.lang.reflect.Field permsServiceField2 = XiotDevDeviceServiceImpl.class.getDeclaredField("permsService");
            permsServiceField2.setAccessible(true);
            permsServiceField2.set(xiotDevDeviceService, permsService);
            
            // Mock other fields
            java.lang.reflect.Field deviceServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("deviceService");
            deviceServiceField.setAccessible(true);
            deviceServiceField.set(xiotDevDeviceService, xiotDevDeviceService);
            
            // Mock prodUtils field
            java.lang.reflect.Field prodUtilsField = XiotDevDeviceServiceImpl.class.getDeclaredField("prodUtils");
            prodUtilsField.setAccessible(true);
            prodUtilsField.set(xiotDevDeviceService, prodUtils);
            
            // Mock prodService field
            java.lang.reflect.Field prodServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("prodService");
            prodServiceField.setAccessible(true);
            prodServiceField.set(xiotDevDeviceService, prodService);
            
            // Mock regionDeviceMapper field
            java.lang.reflect.Field regionDeviceMapperField = XiotDevDeviceServiceImpl.class.getDeclaredField("regionDeviceMapper");
            regionDeviceMapperField.setAccessible(true);
            regionDeviceMapperField.set(xiotDevDeviceService, regionDeviceMapper);
            
            // Mock regionMapper field
            java.lang.reflect.Field regionMapperField = XiotDevDeviceServiceImpl.class.getDeclaredField("regionMapper");
            regionMapperField.setAccessible(true);
            regionMapperField.set(xiotDevDeviceService, regionMapper);
        } catch (Exception e) {
            // Ignore reflection exceptions in tests
        }
        
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        
        // Set up BizContext for tests
        BizContext.setUserId(1L);
        BizContext.setTenantId(1L);
        BizContext.setRoleList(Arrays.asList("ADMIN"));
    }

    @Test
    void testGetMapModelShow() {
        // Given
        List<String> devNos = Arrays.asList("dev1", "dev2");
        
        // When & Then
        assertDoesNotThrow(() -> {
            xiotDevDeviceService.getMapModelShow(devNos);
        });
    }

    @Test
    void testGetPropDataListWithOfflineDevice() {
        // Given
        XiotDevicePropDto propDto = new XiotDevicePropDto();
        propDto.setDeviceNo("testDevice");
        propDto.setProdNo("testProd");
        
        XiotDevDevice device = new XiotDevDevice();
        device.setStatus(DeviceConstant.OFFLINE);
        
        when(deviceMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(device);
        
        // When & Then
        assertDoesNotThrow(() -> {
            List<?> result = xiotDevDeviceService.getPropDataList(propDto);
            assertNotNull(result);
        });
    }
}