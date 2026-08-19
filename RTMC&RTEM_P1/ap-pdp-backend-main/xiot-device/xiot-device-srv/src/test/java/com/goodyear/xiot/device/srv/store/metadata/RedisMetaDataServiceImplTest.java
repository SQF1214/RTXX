package com.goodyear.xiot.device.srv.store.metadata;

import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.service.XiotDevProdModelService;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class RedisMetaDataServiceImplTest {

    @Mock
    private RedisUtil redisUtil;

    @Mock
    private IHisDataStoragePolicyUtil policyUtil;

    @Mock
    private XiotDevProdModelService prodModelService;

    @InjectMocks
    private RedisMetaDataServiceImpl redisMetaDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetMetaDataWithCachedData() {
        // Given
        String tenantId = "tenant1";
        String productNo = "product1";
        JSONObject mockMetaData = new JSONObject();
        mockMetaData.put("key", "value");
        
        when(redisUtil.get(anyString())).thenReturn(mockMetaData);

        // When
        JSONObject result = redisMetaDataService.getMetaData(tenantId, productNo);

        // Then
        assertNotNull(result);
        assertEquals("value", result.getString("key"));
        verify(redisUtil, times(1)).get(anyString());
        verify(prodModelService, never()).getLatestProdModel(anyString(), anyString());
    }

    @Test
    void testGetMetaDataWithoutCachedData() {
        // Given
        String tenantId = "tenant1";
        String productNo = "product1";
        XiotDevProdModel prodModel = new XiotDevProdModel();
        prodModel.setProdModel("{\"key\":\"value\"}");
        
        when(redisUtil.get(anyString())).thenReturn(null);
        when(prodModelService.getLatestProdModel(tenantId, productNo)).thenReturn(prodModel);

        // When
        JSONObject result = redisMetaDataService.getMetaData(tenantId, productNo);

        // Then
        assertNotNull(result);
        assertEquals("value", result.getString("key"));
        verify(redisUtil, times(1)).get(anyString());
        verify(prodModelService, times(1)).getLatestProdModel(tenantId, productNo);
    }

    @Test
    void testUpdateMetaData() {
        // Given
        String tenantId = "tenant1";
        String productNo = "product1";
        String metaData = "{\"key\":\"value\"}";

        // When
        redisMetaDataService.updateMetaData(tenantId, productNo, metaData);

        // Then
        verify(redisUtil, times(1)).set(anyString(), any());
        verify(policyUtil, times(1)).updateModelMap(anyString(), anyString());
    }

    @Test
    void testShadowReport() {
        // Given
        JSONObject shadowData = new JSONObject();
        JSONObject state = new JSONObject();
        JSONObject reported = new JSONObject();
        JSONObject metadata = new JSONObject();
        JSONObject metaReported = new JSONObject();
        
        state.put("reported", reported);
        metadata.put("reported", metaReported);
        shadowData.put("state", state);
        shadowData.put("metadata", metadata);
        
        String key = "testKey";
        String value = "testValue";
        Long timestamp = System.currentTimeMillis();

        // When
        redisMetaDataService.shadowReport(shadowData, key, value, timestamp);

        // Then
        assertEquals(value, shadowData.getJSONObject("state").getJSONObject("reported").getString(key));
        assertNotNull(shadowData.getJSONObject("metadata").getJSONObject("reported").getJSONObject(key));
        assertEquals(timestamp, shadowData.getLong("timestamp"));
    }

    @Test
    void testShadowChildReport() {
        // Given
        JSONObject shadowData = new JSONObject();
        JSONObject state = new JSONObject();
        JSONObject reported = new JSONObject();
        JSONObject metadata = new JSONObject();
        JSONObject metaReported = new JSONObject();
        
        state.put("reported", reported);
        metadata.put("reported", metaReported);
        shadowData.put("state", state);
        shadowData.put("metadata", metadata);
        
        String key = "testKey";
        String value = "testValue";
        Long timestamp = System.currentTimeMillis();
        String parentKey = "parentKey";

        // When
        redisMetaDataService.shadowChildReport(shadowData, key, value, timestamp, parentKey);

        // Then
        JSONObject parentState = shadowData.getJSONObject("state").getJSONObject("reported").getJSONObject(parentKey);
        JSONObject parentMeta = shadowData.getJSONObject("metadata").getJSONObject("reported").getJSONObject(parentKey);
        
        assertNotNull(parentState);
        assertEquals(value, parentState.getString(key));
        assertNotNull(parentMeta);
        assertNotNull(parentMeta.getJSONObject(key));
        assertEquals(timestamp, shadowData.getLong("timestamp"));
    }
}