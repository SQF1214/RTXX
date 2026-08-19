package com.goodyear.xiot.alarm.srv.job;

import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfiguration;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfigurationDetails;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.models.CollectFaultsModel;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricsQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmDetectionJobHandleMethodsTest {

    @InjectMocks
    private AlarmDetectionJob alarmDetectionJob;

    @Mock
    private AlarmConfigurationService alarmConfigurationService;

    @Mock
    private AlarmConfigurationDetailsService alarmConfigurationDetailsService;

    @Mock
    private AlarmLogService alarmLogService;

    @Mock
    private AlarmLogDetailsService alarmLogDetailsService;

    @Mock
    private DevRpcClient devRpcClient;

    @Mock
    private AlarmControlMapper alarmControlMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 设置AlarmDetectionJob中的依赖注入
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmConfigurationService", alarmConfigurationService);
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmConfigurationDetailsService", alarmConfigurationDetailsService);
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmLogService", alarmLogService);
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmLogDetailsService", alarmLogDetailsService);
        ReflectionTestUtils.setField(alarmDetectionJob, "devRpcClient", devRpcClient);
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmControlMapper", alarmControlMapper);
    }

    @Test
    void testHandleSingleWithGreaterThanTrendAndMultilevel() throws Exception {
        // 准备测试数据
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend(">");
        details.setThreshold("50");
        details.setThreshold2("80");
        details.setDataPointId("P-M-123");
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data = new DeviceMetricData();
        data.setValue("90"); // 大于阈值80，应该触发级别2报警
        data.setDateTime(new Date());

        List<DeviceMetricData> dataList = Arrays.asList(data);

        // 设置模拟行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList);

        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
                "handleSingle", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
        method.setAccessible(true);
        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);

        // 验证结果
        assertNotNull(result);
        assertEquals("2", result.getLevel());
        verify(devRpcClient, times(1)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
    }

    @Test
    void testHandleSingleWithGreaterThanTrendAndLevel1() throws Exception {
        // 准备测试数据
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend(">");
        details.setThreshold("50");
        details.setThreshold2("80");
        details.setDataPointId("P-M-123");
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data = new DeviceMetricData();
        data.setValue("60"); // 大于阈值50但小于80，应该触发级别1报警
        data.setDateTime(new Date());

        List<DeviceMetricData> dataList = Arrays.asList(data);

        // 设置模拟行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList);

        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
                "handleSingle", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
        method.setAccessible(true);
        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);

        // 验证结果
        assertNotNull(result);
        assertEquals("1", result.getLevel());
        verify(devRpcClient, times(1)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
    }

    @Test
    void testHandleSingleWithLessThanTrendAndMultilevel() throws Exception {
        // 准备测试数据
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend("<");
        details.setThreshold("50");
        details.setThreshold2("20");
        details.setDataPointId("P-M-123");
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data = new DeviceMetricData();
        data.setValue("10"); // 小于阈值20，应该触发级别2报警
        data.setDateTime(new Date());

        List<DeviceMetricData> dataList = Arrays.asList(data);

        // 设置模拟行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList);

        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
                "handleSingle", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
        method.setAccessible(true);
        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);

        // 验证结果
        assertNotNull(result);
        assertEquals("2", result.getLevel());
        verify(devRpcClient, times(1)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
    }

    @Test
    void testHandleSingleWithOutTrend() throws Exception {
        // 准备测试数据
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend("out");
        details.setThreshold("50-100");
        details.setThreshold2("30-120");
        details.setDataPointId("P-M-123");
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data = new DeviceMetricData();
        data.setValue("130"); // 大于阈值120，应该触发级别2报警
        data.setDateTime(new Date());

        List<DeviceMetricData> dataList = Arrays.asList(data);

        // 设置模拟行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList);

        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
                "handleSingle", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
        method.setAccessible(true);
        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);

        // 验证结果
        assertNotNull(result);
        assertEquals("2", result.getLevel());
        verify(devRpcClient, times(1)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
    }

    @Test
    void testHandleSingleWithInTrend() throws Exception {
        // 准备测试数据
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend("in");
        details.setThreshold("50-100");
        details.setThreshold2("30-120");
        details.setDataPointId("P-M-123");
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data = new DeviceMetricData();
        data.setValue("130"); // 大于阈值120，应该触发级别2报警
        data.setDateTime(new Date());

        List<DeviceMetricData> dataList = Arrays.asList(data);

        // 设置模拟行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList);

        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
                "handleSingle", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
        method.setAccessible(true);
        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);

        // 验证结果
        assertNotNull(result);
        assertEquals("2", result.getLevel());
        verify(devRpcClient, times(1)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
    }

//    @Test
//    void testHandleDifference() throws Exception {
//        // 准备测试数据
//        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
//
//        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
//        alarmConfiguration.setIsMultilevel(true);
//        alarmConfiguration.setLevel("1");
//
//        AlarmConfigurationDetails details1 = new AlarmConfigurationDetails();
//        details1.setTrend(">");
//        details1.setThreshold("10");
//        details1.setThreshold2("20");
//        details1.setDataPointId("P-M-123");
//
//        AlarmConfigurationDetails details2 = new AlarmConfigurationDetails();
//        details2.setDataPointId("P-M-124");
//
//        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details1, details2));
//
//        DeviceMetricData data1 = new DeviceMetricData();
//        data1.setValue("30");
//        data1.setDateTime(new Date());
//
//        DeviceMetricData data2 = new DeviceMetricData();
//        data2.setValue("5");
//        data2.setDateTime(new Date());
//
//        List<DeviceMetricData> dataList1 = Arrays.asList(data1);
//        List<DeviceMetricData> dataList2 = Arrays.asList(data2);
//
//        // 设置模拟行为
//        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
//                .thenReturn(dataList1, dataList2);
//
//        // 使用反射调用私有方法
//        Method method = AlarmDetectionJob.class.getDeclaredMethod(
//                "handleDifference", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
//        method.setAccessible(true);
//        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);
//
//        // 验证结果
//        assertNotNull(result);
//        assertEquals("2", result.getLevel()); // 差值为25，大于阈值20，应触发级别2报警
//        verify(devRpcClient, times(2)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
//    }

    @Test
    void testHandleVoltage() throws Exception {
        // 准备测试数据
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend(">");
        details.setThreshold("0.1");
        details.setThreshold2("0.2");
        details.setBaseLine("220");
        details.setDataPointId("P-M-123");
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details, details, details));

        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("280"); // (280-220)/220 = 0.27 > 0.2，触发级别2报警
        data1.setDateTime(new Date());

        DeviceMetricData data2 = new DeviceMetricData();
        data2.setValue("220");
        data2.setDateTime(new Date());

        DeviceMetricData data3 = new DeviceMetricData();
        data3.setValue("220");
        data3.setDateTime(new Date());

        List<DeviceMetricData> dataList1 = Arrays.asList(data1);
        List<DeviceMetricData> dataList2 = Arrays.asList(data2);
        List<DeviceMetricData> dataList3 = Arrays.asList(data3);

        // 设置模拟行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList1, dataList2, dataList3);

        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
                "handleVoltage", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
        method.setAccessible(true);
        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);

        // 验证结果
        assertNotNull(result);
        assertEquals("2", result.getLevel());
        verify(devRpcClient, times(3)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
    }

    @Test
    void testHandleCurrent() throws Exception {
        // 准备测试数据
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend(">");
        details.setThreshold("0.1");
        details.setThreshold2("0.2");
        details.setDataPointId("P-M-123");
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details, details, details));

        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("30");
        data1.setDateTime(new Date());

        DeviceMetricData data2 = new DeviceMetricData();
        data2.setValue("20");
        data2.setDateTime(new Date());

        DeviceMetricData data3 = new DeviceMetricData();
        data3.setValue("10");
        data3.setDateTime(new Date());

        // 平均值 = (30+20+10)/3 = 20
        // 不平衡度: i1=|30-20|/20=0.5, i2=|20-20|/20=0, i3=|10-20|/20=0.5
        // 最大值为0.5，大于阈值0.2，应触发级别2报警

        List<DeviceMetricData> dataList1 = Arrays.asList(data1);
        List<DeviceMetricData> dataList2 = Arrays.asList(data2);
        List<DeviceMetricData> dataList3 = Arrays.asList(data3);

        // 设置模拟行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList1, dataList2, dataList3);

        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
                "handleCurrent", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
        method.setAccessible(true);
        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);

        // 验证结果
        assertNotNull(result);
        assertEquals("2", result.getLevel());
        verify(devRpcClient, times(3)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
    }

    @Test
    void testHandleCollection() throws Exception {
        // 准备测试数据
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setThreshold("5");
        details.setThreshold2("10");
        details.setDataPointId("P-M-123");
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("100");
        data1.setDateTime(new Date(System.currentTimeMillis() - 20 * 60 * 1000)); // 20分钟前

        DeviceMetricData data2 = new DeviceMetricData();
        data2.setValue("100");
        data2.setDateTime(new Date()); // 现在

        List<DeviceMetricData> dataList = Arrays.asList(data1, data2);

        // 设置模拟行为
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList)  // handleCollection方法调用
                .thenReturn(new ArrayList<>()) // checkInProd方法第一次调用，返回空列表表示非生产状态
                .thenReturn(new ArrayList<>()); // checkInProd方法第二次调用，返回空列表表示非生产状态

        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
                "handleCollection", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
        method.setAccessible(true);
        AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);

        // 验证结果
        assertNull(result); // 由于checkInProd方法返回false（非生产状态），所以应该返回null
        
        // 验证devRpcClient.queryDeviceMetrics被调用了3次
        verify(devRpcClient, times(3)).queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class));
    }
    
    @Test
    void testCreateAlarm() throws Exception {
        // 准备测试数据
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setLevel("1");
        alarmLog.setAlarmData("{\"test\": \"data\"}");
        
        // 设置模拟行为
        when(alarmLogService.save(any(AlarmLog.class))).thenReturn(true);
        
        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod("createAlarm", AlarmLog.class);
        method.setAccessible(true);
        method.invoke(alarmDetectionJob, alarmLog);
        
        // 验证结果
        verify(alarmLogService, times(1)).save(any(AlarmLog.class));
        verify(alarmLogDetailsService, times(1)).addDetails(any());
    }
    
    @Test
    void testHandleUpgrade() throws Exception {
        // 准备测试数据
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setLevel("1");
        alarmLog.setAlarmLogId(1L);
        
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setName("Test Alarm");
        
        Date date = new Date();
        
        // 设置模拟行为
        when(alarmLogService.updateById(any(AlarmLog.class))).thenReturn(true);
        
        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
            "handleUpgrade", AlarmLog.class, AlarmConfiguration.class, Date.class, String.class);
        method.setAccessible(true);
        method.invoke(alarmDetectionJob, alarmLog, alarmConfiguration, date, "rtem");
        
        // 验证结果
        verify(alarmLogService, times(1)).updateById(any(AlarmLog.class));
        verify(alarmLogDetailsService, times(1)).sendEmail(
            any(AlarmLog.class), anyString(), anyList(), eq(false), anyString(), anyString(), any());
        assertEquals("2", alarmLog.getLevel());
    }
    
    @Test
    void testGetIndex() throws Exception {
        // 直接调用静态方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod("getIndex", String.class);
        method.setAccessible(true);
        
        // 测试以P-E开头的情况
        String result1 = (String) method.invoke(alarmDetectionJob, "P-E-123");
        assertEquals("device_metrics", result1);
        
        // 测试以P-M-4-Temp开头的情况
        String result2 = (String) method.invoke(alarmDetectionJob, "P-M-4-Temp-123");
        assertEquals("es-mixer_metric", result2);
        
        // 测试其他情况
        String result3 = (String) method.invoke(alarmDetectionJob, "P-M-123");
        assertEquals("device_metrics_electricity", result3);
    }
    
    @Test
    void testGetBusinessType() throws Exception {
        // 直接调用静态方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod("getBusinessType", String.class);
        method.setAccessible(true);
        
        // 测试以P-E开头的情况
        String result1 = (String) method.invoke(alarmDetectionJob, "P-E-123");
        assertEquals("rtmc", result1);
        
        // 测试其他情况
        String result2 = (String) method.invoke(alarmDetectionJob, "P-M-123");
        assertEquals("rtem", result2);
    }
    
    @Test
    void testCompareValue() throws Exception {
        // 使用反射调用静态方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod(
            "compareValue", Float.class, String.class, Float.class);
        method.setAccessible(true);
        
        // 测试大于情况
        Boolean result1 = (Boolean) method.invoke(null, 5.0f, ">", 3.0f);
        assertTrue(result1);
        
        // 测试小于情况
        Boolean result2 = (Boolean) method.invoke(null, 2.0f, "<", 3.0f);
        assertTrue(result2);
        
        // 测试等于情况
        Boolean result3 = (Boolean) method.invoke(null, 3.0f, "=", 3.0f);
        assertTrue(result3);
        
        // 测试大于等于情况
        Boolean result4 = (Boolean) method.invoke(null, 3.0f, ">=", 3.0f);
        assertTrue(result4);
        
        // 测试小于等于情况
        Boolean result5 = (Boolean) method.invoke(null, 3.0f, "<=", 3.0f);
        assertTrue(result5);
    }
}