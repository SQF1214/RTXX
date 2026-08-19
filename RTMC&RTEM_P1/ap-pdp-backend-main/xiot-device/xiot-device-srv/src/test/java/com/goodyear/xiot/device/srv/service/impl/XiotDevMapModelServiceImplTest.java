package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.lang.Assert;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.vo.MapDevModelDataRespVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.srv.store.service.AbstractStoragePolicy;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class XiotDevMapModelServiceImplTest {

    @InjectMocks
    private XiotDevMapModelServiceImpl mapModelService;

    @Mock
    private XiotDevDeviceService deviceService;

    @Mock
    private IHisDataStoragePolicyUtil policyUtil;

    @Mock
    private ProdUtils prodUtils;

    @Mock
    private AbstractStoragePolicy storagePolicy;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetDevModelsData() {
        // Given
        Long devId = 1L;
        String tenantId = "1"; // 模拟从BizContext获取的租户ID
        
        // 设置BizContext中的租户ID
        BizContext.setTenantId(1L);

        XiotDevDeviceVo deviceVo = new XiotDevDeviceVo();
        deviceVo.setId(1L);
        deviceVo.setDevNo("dev1");

        com.goodyear.xiot.device.api.model.dto.XiotDevProdDto prodInfo = new com.goodyear.xiot.device.api.model.dto.XiotDevProdDto();
        prodInfo.setProdNo("prod1");
        deviceVo.setProdInfo(prodInfo);

        List<JSONObject> properties = new ArrayList<>();
        JSONObject property = new JSONObject();
        property.put(MetaDataConstant.MODEL_METRIC, "testMetric");
        property.put(MetaDataConstant.PROPERTY_SHOW_IN_MAP, true);
        properties.add(property);

        List<MapDevModelDataRespVo> expectedData = new ArrayList<>();
        MapDevModelDataRespVo respVo = new MapDevModelDataRespVo();
        respVo.setMetric("testMetric");
        expectedData.add(respVo);

        when(deviceService.findById(devId)).thenReturn(deviceVo);
        when(prodUtils.getModelProperties(tenantId, "prod1")).thenReturn(properties);
        when(policyUtil.getStoragePolicy(anyString(), anyString())).thenReturn(storagePolicy);
        when(storagePolicy.getDevDataForMap(anyString(), anyString(), anyString(), any(List.class))).thenReturn(expectedData);

        // When
        List<MapDevModelDataRespVo> result = mapModelService.getDevModelsData(devId);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("testMetric", result.get(0).getMetric());
        verify(deviceService, times(1)).findById(devId);
        verify(prodUtils, times(1)).getModelProperties(tenantId, "prod1");
        verify(policyUtil, times(1)).getStoragePolicy(tenantId, "prod1");
        verify(storagePolicy, times(1)).getDevDataForMap(anyString(), anyString(), anyString(), any(List.class));
        
        // 清理BizContext
        BizContext.clear();
    }
}