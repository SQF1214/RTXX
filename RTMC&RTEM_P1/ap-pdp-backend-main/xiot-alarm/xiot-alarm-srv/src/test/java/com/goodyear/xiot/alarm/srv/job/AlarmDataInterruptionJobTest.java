package com.goodyear.xiot.alarm.srv.job;

import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.client.SystemRpcClient;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Date;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmDataInterruptionJobTest {

    @InjectMocks
    private AlarmDataInterruptionJob alarmDataInterruptionJob;

    @Mock
    private DevRpcClient devRpcClient;
    
    @Mock
    private StringRedisTemplate redisTemplate;
    
    @Mock
    private SystemRpcClient systemRpcClient;
    
    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testConstructor() {
        assertNotNull(alarmDataInterruptionJob);
    }

    @Test
    void testGetTimeMinutesAgo() {
        Date now = new Date();
        Date result = AlarmDataInterruptionJob.getTimeMinutesAgo(now, 30);
        assertNotNull(result);
        assertTrue(result.before(now));
    }

    @Test
    void testGetTimeOfLastOneDataWithEmptyResult() {
        // 准备测试数据
        DeviceMetricData deviceMetricData = new DeviceMetricData();
        deviceMetricData.setDateTime(new Date());
        List<DeviceMetricData> dataList = new ArrayList<>();
        
        // Mock DevRpcClient的行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any())).thenReturn(dataList);

        // 调用被测试方法
        Date result = alarmDataInterruptionJob.getTimeOfLastOneData("P-E-3-PH-1");

        // 验证结果
        assertNull(result);
    }

    @Test
    void testGetTimeOfLastOneDataWithResult() {
        // 准备测试数据
        Date testDate = new Date();
        DeviceMetricData deviceMetricData = new DeviceMetricData();
        deviceMetricData.setDateTime(testDate);
        List<DeviceMetricData> dataList = new ArrayList<>();
        dataList.add(deviceMetricData);
        
        // Mock DevRpcClient的行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any())).thenReturn(dataList);

        // 调用被测试方法
        Date result = alarmDataInterruptionJob.getTimeOfLastOneData("P-E-3-PH-1");

        // 验证结果
        assertNotNull(result);
        assertEquals(testDate, result);
    }
}