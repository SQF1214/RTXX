package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdModelDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelDataMetric;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelDataVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdModelMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.store.service.IMetaDataService;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevProdModelServiceImplTest {

    @Mock
    private XiotDevProdModelMapper xiotDevProdModelMapper;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private XiotDevDeviceService xiotDevDeviceService;

    @Mock
    private RedisUtil redisUtil;

    @Mock
    private IMetaDataService iMetaDataService;

    @Mock
    private HisDataStorageEngine storageEngine;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private XiotDevProdModelServiceImpl xiotDevProdModelService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        XiotDevProdModelServiceImpl service = new XiotDevProdModelServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        XiotDevProdModelServiceImpl service = new XiotDevProdModelServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof XiotDevProdModelServiceImpl);
    }

    @Test
    void testGetLatestProdModelWithProdId() {
        // Given
        Long prodId = 1L;
        XiotDevProdModelDto modelDto = new XiotDevProdModelDto();
        modelDto.setProdId(prodId);
        List<XiotDevProdModelDto> modelDtos = new ArrayList<>();
        modelDtos.add(modelDto);

        when(xiotDevProdModelMapper.getPage(any(QueryWrapper.class))).thenReturn(modelDtos);

        // When
        XiotDevProdModel result = xiotDevProdModelService.getLatestProdModel(prodId);

        // Then
        assertNotNull(result);
        assertEquals(prodId, result.getProdId());
        verify(xiotDevProdModelMapper).getPage(any(QueryWrapper.class));
    }

    @Test
    void testGetLatestProdModelWithProdIdReturnsNull() {
        // Given
        Long prodId = 1L;
        List<XiotDevProdModelDto> modelDtos = new ArrayList<>();

        when(xiotDevProdModelMapper.getPage(any(QueryWrapper.class))).thenReturn(modelDtos);

        // When
        XiotDevProdModel result = xiotDevProdModelService.getLatestProdModel(prodId);

        // Then
        assertNull(result);
        verify(xiotDevProdModelMapper).getPage(any(QueryWrapper.class));
    }

    @Test
    void testGetLatestProdModelWithTenantIdAndProdNo() {
        // Given
        String tenantId = "tenant1";
        String prodNo = "prod1";
        XiotDevProdModelDto modelDto = new XiotDevProdModelDto();
        modelDto.setProdId(1L);
        List<XiotDevProdModelDto> modelDtos = new ArrayList<>();
        modelDtos.add(modelDto);

        when(xiotDevProdModelMapper.getPage(any(QueryWrapper.class))).thenReturn(modelDtos);

        // When
        XiotDevProdModel result = xiotDevProdModelService.getLatestProdModel(tenantId, prodNo);

        // Then
        assertNotNull(result);
        verify(xiotDevProdModelMapper).getPage(any(QueryWrapper.class));
    }

    @Test
    void testGetLatestProdModelWithTenantIdAndProdNoReturnsNull() {
        // Given
        String tenantId = "tenant1";
        String prodNo = "prod1";
        List<XiotDevProdModelDto> modelDtos = new ArrayList<>();

        when(xiotDevProdModelMapper.getPage(any(QueryWrapper.class))).thenReturn(modelDtos);

        // When
        XiotDevProdModel result = xiotDevProdModelService.getLatestProdModel(tenantId, prodNo);

        // Then
        assertNull(result);
        verify(xiotDevProdModelMapper).getPage(any(QueryWrapper.class));
    }

    @Test
    void testGetByDevIds() {
        // Given
        ArrayList<Long> devIds = new ArrayList<>();
        devIds.add(1L);
        XiotDevDeviceVo deviceVo = new XiotDevDeviceVo();
        deviceVo.setDevNo("dev1");
        
        com.goodyear.xiot.device.api.model.dto.XiotDevProdDto prodInfo = new com.goodyear.xiot.device.api.model.dto.XiotDevProdDto();
        prodInfo.setProdNo("prod1");
        deviceVo.setProdInfo(prodInfo);
        
        String prefix = "tenant1:prod1:dev1:";

        Set<String> keys = new HashSet<>();
        keys.add(prefix + "key1");
        keys.add(prefix + "struct:child");

        when(xiotDevDeviceService.findById(1L)).thenReturn(deviceVo);
        when(redisUtil.getMatchKeys(anyString())).thenReturn(keys);
        when(valueOperations.get(prefix + "key1")).thenReturn("value1:123456789012");
        when(valueOperations.get(prefix + "struct:child")).thenReturn("value2:123456789012");

        // When
        List<XiotDevProdModelDataVo> result = xiotDevProdModelService.getByDevIds(devIds);

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
        XiotDevProdModelDataVo dataVo = result.get(0);
        assertEquals(deviceVo, dataVo.getXiotDevDeviceVo());
        assertNotNull(dataVo.getModelDataMetrics());
    }

    @Test
    void testAddProdModel() {
        // Given
        XiotDevProdModelVo modelVo = new XiotDevProdModelVo();
        modelVo.setProdId(1L);
        modelVo.setProdModel("{\"profiles\":{},\"services\":[],\"properties\":[],\"events\":[]}");
        String prodNo = "prod1";

        // When & Then
        assertThrows(Exception.class, () -> xiotDevProdModelService.addProdModel(modelVo, prodNo));
    }

    @Test
    void testGetInitProdModel() {
        // Given
        Long prodId = 1L;
        String prodNo = "prod1";
        String storePolicy = "policy1";

        // When
        XiotDevProdModelVo result = xiotDevProdModelService.getInitProdModel(prodId, prodNo, storePolicy);

        // Then
        assertNotNull(result);
        assertEquals(prodId, result.getProdId());
        assertTrue(result.getProdModel().contains("productKey"));
        assertTrue(result.getProdModel().contains(prodNo));
        assertTrue(result.getProdModel().contains(MetaDataConstant.METADATA_TYPE_PROFILES));
        assertTrue(result.getProdModel().contains(DeviceConstant.DEFAULT_STORE_POLICY) || result.getProdModel().contains(storePolicy));
    }
}