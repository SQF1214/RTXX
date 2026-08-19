package com.goodyear.xiot.alarm.srv.client;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.AlarmInfo;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricsQuery;
import com.goodyear.xiot.device.api.model.dto.es.SkuAvgEnergyTableVo;
import com.goodyear.xiot.device.api.model.vo.SyncSnapshotVo;
import com.goodyear.xiot.device.api.service.IDevRcpApi;
import com.goodyear.xiot.device.api.service.IDevRcpEsApi;
import com.goodyear.xiot.system.api.mail.rpc.INoticeConfigGTYRpcApi;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DevRpcClientTest {

    @InjectMocks
    private DevRpcClient devRpcClient;

    @Mock
    private IDevRcpApi devRcpApi;

    @Mock
    private IDevRcpEsApi iDevRcpEsApi;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        devRpcClient.devRcpApi = devRcpApi;
        devRpcClient.iDevRcpEsApi = iDevRcpEsApi;
    }

    @Test
    void testGetProdByProdNo_Success() {
        // 准备测试数据
        String prodNo = "PROD001";
        XiotDevProdDto prodDto = new XiotDevProdDto();
        R<XiotDevProdDto> response = new R<>(prodDto);

        // 设置mock行为
        when(devRcpApi.getProdByNo(prodNo)).thenReturn(response);

        // 执行测试
        XiotDevProdDto result = devRpcClient.getProdByProdNo(prodNo);

        // 验证结果
        assertNotNull(result);
        assertEquals(prodDto, result);
        verify(devRcpApi).getProdByNo(prodNo);
    }

    @Test
    void testGetProdByProdNo_Failure() {
        // 准备测试数据
        String prodNo = "PROD001";
        R<XiotDevProdDto> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(devRcpApi.getProdByNo(prodNo)).thenReturn(response);

        // 执行测试
        XiotDevProdDto result = devRpcClient.getProdByProdNo(prodNo);

        // 验证结果
        assertNull(result);
        verify(devRcpApi).getProdByNo(prodNo);
    }

    @Test
    void testGetDevById_Success() {
        // 准备测试数据
        Long devId = 1L;
        XiotDevDeviceDto deviceDto = new XiotDevDeviceDto();
        R<XiotDevDeviceDto> response = new R<>(deviceDto);

        // 设置mock行为
        when(devRcpApi.getDevById(devId)).thenReturn(response);

        // 执行测试
        XiotDevDeviceDto result = devRpcClient.getDevById(devId);

        // 验证结果
        assertNotNull(result);
        assertEquals(deviceDto, result);
        verify(devRcpApi).getDevById(devId);
    }

    @Test
    void testGetDevById_Failure() {
        // 准备测试数据
        Long devId = 1L;
        R<XiotDevDeviceDto> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(devRcpApi.getDevById(devId)).thenReturn(response);

        // 执行测试
        XiotDevDeviceDto result = devRpcClient.getDevById(devId);

        // 验证结果
        assertNull(result);
        verify(devRcpApi).getDevById(devId);
    }

    @Test
    void testGetDevByDevNo_Success() {
        // 准备测试数据
        String devNo = "DEV001";
        XiotDevDeviceDto deviceDto = new XiotDevDeviceDto();
        R<XiotDevDeviceDto> response = new R<>(deviceDto);

        // 设置mock行为
        when(devRcpApi.getDev(devNo)).thenReturn(response);

        // 执行测试
        XiotDevDeviceDto result = devRpcClient.getDevByDevNo(devNo);

        // 验证结果
        assertNotNull(result);
        assertEquals(deviceDto, result);
        verify(devRcpApi).getDev(devNo);
    }

    @Test
    void testGetDevByDevNo_Failure() {
        // 准备测试数据
        String devNo = "DEV001";
        R<XiotDevDeviceDto> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(devRcpApi.getDev(devNo)).thenReturn(response);

        // 执行测试
        XiotDevDeviceDto result = devRpcClient.getDevByDevNo(devNo);

        // 验证结果
        assertNull(result);
        verify(devRcpApi).getDev(devNo);
    }

    @Test
    void testQueryDeviceMetrics_Success() {
        // 准备测试数据
        String index = "device_metrics";
        DeviceMetricsQuery query = new DeviceMetricsQuery();
        List<DeviceMetricData> dataList = new ArrayList<>();
        R<List<DeviceMetricData>> response = new R<>(dataList);

        // 设置mock行为
        when(iDevRcpEsApi.queryDeviceMetrics(index, query)).thenReturn(response);

        // 执行测试
        List<DeviceMetricData> result = devRpcClient.queryDeviceMetrics(index, query);

        // 验证结果
        assertNotNull(result);
        assertEquals(dataList, result);
        verify(iDevRcpEsApi).queryDeviceMetrics(index, query);
    }

    @Test
    void testQueryDeviceMetrics_Failure() {
        // 准备测试数据
        String index = "device_metrics";
        DeviceMetricsQuery query = new DeviceMetricsQuery();
        R<List<DeviceMetricData>> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(iDevRcpEsApi.queryDeviceMetrics(index, query)).thenReturn(response);

        // 执行测试
        List<DeviceMetricData> result = devRpcClient.queryDeviceMetrics(index, query);

        // 验证结果
        assertNull(result);
        verify(iDevRcpEsApi).queryDeviceMetrics(index, query);
    }

    @Test
    void testGetSkuAvgEnergyBySku_Success() {
        // 准备测试数据
        String sku = "SKU001";
        SkuAvgEnergyTableVo energyVo = new SkuAvgEnergyTableVo();
        R<SkuAvgEnergyTableVo> response = new R<>(energyVo);

        // 设置mock行为
        when(iDevRcpEsApi.getSkuAvgEnergyBySku(sku)).thenReturn(response);

        // 执行测试
        SkuAvgEnergyTableVo result = devRpcClient.getSkuAvgEnergyBySku(sku);

        // 验证结果
        assertNotNull(result);
        assertEquals(energyVo, result);
        verify(iDevRcpEsApi).getSkuAvgEnergyBySku(sku);
    }

    @Test
    void testGetSkuAvgEnergyBySku_Failure() {
        // 准备测试数据
        String sku = "SKU001";
        R<SkuAvgEnergyTableVo> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(iDevRcpEsApi.getSkuAvgEnergyBySku(sku)).thenReturn(response);

        // 执行测试
        SkuAvgEnergyTableVo result = devRpcClient.getSkuAvgEnergyBySku(sku);

        // 验证结果
        assertNull(result);
        verify(iDevRcpEsApi).getSkuAvgEnergyBySku(sku);
    }

    @Test
    void testGetExtruderDownTimes_Success() {
        // 准备测试数据
        LocalDateTime startTime = LocalDateTime.now().minusDays(1);
        LocalDateTime endTime = LocalDateTime.now();
        Long downTimes = 5L;
        R<Long> response = new R<>(downTimes);

        // 设置mock行为
        when(devRcpApi.getExtruderDownTimes(startTime, endTime)).thenReturn(response);

        // 执行测试
        Long result = devRpcClient.getExtruderDownTimes(startTime, endTime);

        // 验证结果
        assertNotNull(result);
        assertEquals(downTimes, result);
        verify(devRcpApi).getExtruderDownTimes(startTime, endTime);
    }

    @Test
    void testGetExtruderDownTimes_Failure() {
        // 准备测试数据
        LocalDateTime startTime = LocalDateTime.now().minusDays(1);
        LocalDateTime endTime = LocalDateTime.now();
        R<Long> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(devRcpApi.getExtruderDownTimes(startTime, endTime)).thenReturn(response);

        // 执行测试
        Long result = devRpcClient.getExtruderDownTimes(startTime, endTime);

        // 验证结果
        assertNull(result);
        verify(devRcpApi).getExtruderDownTimes(startTime, endTime);
    }

    @Test
    void testSyncSnapshot_Success() {
        // 准备测试数据
        SyncSnapshotVo syncSnapshotVo = new SyncSnapshotVo();
        String resultStr = "success";
        R<String> response = new R<>(resultStr);

        // 设置mock行为
        when(devRcpApi.syncSnapshot(syncSnapshotVo)).thenReturn(response);

        // 执行测试
        String result = devRpcClient.syncSnapshot(syncSnapshotVo);

        // 验证结果
        assertNotNull(result);
        assertEquals(resultStr, result);
        verify(devRcpApi).syncSnapshot(syncSnapshotVo);
    }

    @Test
    void testSyncSnapshot_Failure() {
        // 准备测试数据
        SyncSnapshotVo syncSnapshotVo = new SyncSnapshotVo();
        R<String> response = new R<>();
        response.setCode(R.FAIL);

        // 设置mock行为
        when(devRcpApi.syncSnapshot(syncSnapshotVo)).thenReturn(response);

        // 执行测试
        String result = devRpcClient.syncSnapshot(syncSnapshotVo);

        // 验证结果
        assertNull(result);
        verify(devRcpApi).syncSnapshot(syncSnapshotVo);
    }
}