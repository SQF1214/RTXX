package com.goodyear.xiot.alarm.srv.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.models.CollectFaultsModel;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricsQuery;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.scheduling.annotation.Scheduled;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Slf4j
class AlarmDetectionJobTest2 {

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
    }

    @Test
    void testAlarmDetectionScheduledAnnotation() throws Exception {
        Method method = AlarmDetectionJob.class.getDeclaredMethod("alarmDetection");
        Scheduled annotation = method.getAnnotation(Scheduled.class);
        assertNotNull(annotation);
        assertEquals(60000, annotation.fixedRate());
    }

    @Test
    void testHandleSingleWithOutTrend() {
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend("out");
        details.setThreshold("50-100");
        details.setThreshold2("30-120");
        details.setDataPointId("P-M-123"); // 添加数据点ID
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("25"); // 小于30，应该触发级别2报警 (out趋势下，< threshold2_1)
        data1.setDateTime(new Date());

        List<DeviceMetricData> dataList = Arrays.asList(data1);

        // Mock ES查询结果
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList);

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "handleSingle", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
            method.setAccessible(true);
            AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);
            assertNotNull(result);
            // 对于多级报警且out趋势，值为25(<30)，应该触发级别2的报警
            assertEquals("2", result.getLevel());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            fail("Unexpected exception: " + e.getMessage());
        }
    }

    @Test
    void testHandleSingleWithInTrend() {
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend("in");
        details.setThreshold("50-100");
        details.setThreshold2("30-120");
        details.setDataPointId("P-M-123"); // 添加数据点ID
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("25"); // 小于30，应该触发级别2报警 (in趋势下，< threshold2_2)
        data1.setDateTime(new Date());

        List<DeviceMetricData> dataList = Arrays.asList(data1);

        // Mock ES查询结果
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList);

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "handleSingle", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
            method.setAccessible(true);
            AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);
            assertNotNull(result);
            // 对于多级报警且in趋势，值为25(<30)，应该触发级别2的报警
            assertEquals("2", result.getLevel());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            fail("Unexpected exception: " + e.getMessage());
        }
    }

    @Test
    void testHandleDifference() {
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details1 = new AlarmConfigurationDetails();
        details1.setTrend(">");
        details1.setThreshold("10");
        details1.setThreshold2("20");
        details1.setDataPointId("P-M-123"); // 添加数据点ID
        
        AlarmConfigurationDetails details2 = new AlarmConfigurationDetails();
        details2.setDataPointId("P-M-124"); // 添加数据点ID
        
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details1, details2));

        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("30");
        data1.setDateTime(new Date());

        DeviceMetricData data2 = new DeviceMetricData();
        data2.setValue("5");
        data2.setDateTime(new Date());

        List<DeviceMetricData> dataList1 = Arrays.asList(data1);
        List<DeviceMetricData> dataList2 = Arrays.asList(data2);

        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList1, dataList2);

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "handleDifference", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
            method.setAccessible(true);
            AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);
            assertNotNull(result);
            // 差值为25，大于阈值20，应该触发级别2的报警
            assertEquals("2", result.getLevel());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            fail("Unexpected exception: " + e.getMessage());
        }
    }

    @Test
    void testHandleVoltage() {
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend(">");
        details.setThreshold("0.1");
        details.setThreshold2("0.2");
        details.setBaseLine("220");
        details.setDataPointId("P-M-123"); // 添加数据点ID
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

        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList1, dataList2, dataList3);

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "handleVoltage", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
            method.setAccessible(true);
            AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);
            assertNotNull(result);
            // 电压不平衡度为0.27，大于阈值0.2，应该触发级别2的报警
            assertEquals("2", result.getLevel());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            fail("Unexpected exception: " + e.getMessage());
        }
    }

    @Test
    void testHandleCurrent() {
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setTrend(">");
        details.setThreshold("0.1");
        details.setThreshold2("0.2");
        details.setDataPointId("P-M-123"); // 添加数据点ID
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

        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList1, dataList2, dataList3);

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "handleCurrent", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
            method.setAccessible(true);
            AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);
            assertNotNull(result);
            // 电流不平衡度为0.5，大于阈值0.2，应该触发级别2的报警
            assertEquals("2", result.getLevel());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            fail("Unexpected exception: " + e.getMessage());
        }
    }

    @Test
    void testHandleCollection() {
        DeviceMetricsQuery deviceMetricsQuery = new DeviceMetricsQuery();
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setLevel("1");

        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setThreshold("5");
        details.setThreshold2("10");
        details.setDataPointId("P-M-123"); // 添加数据点ID
        alarmConfiguration.setAlarmConfigurationDetailsList(Arrays.asList(details));

        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("100");
        data1.setDateTime(new Date(System.currentTimeMillis() - 20 * 60 * 1000)); // 20分钟前

        DeviceMetricData data2 = new DeviceMetricData();
        data2.setValue("100");
        data2.setDateTime(new Date()); // 现在

        List<DeviceMetricData> dataList = Arrays.asList(data1, data2);

        // Mock ES查询结果 - 注意handleCollection方法会调用checkInProd方法，所以需要模拟多个调用
        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(dataList)  // handleCollection方法调用
                .thenReturn(new ArrayList<>()); // checkInProd方法调用，返回空列表表示非生产状态

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "handleCollection", DeviceMetricsQuery.class, AlarmConfiguration.class, AlarmLog.class, Boolean.class);
            method.setAccessible(true);
            AlarmLog result = (AlarmLog) method.invoke(alarmDetectionJob, deviceMetricsQuery, alarmConfiguration, null, false);
            // 由于checkInProd方法返回false（非生产状态），所以这里应该返回null
            assertNull(result);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            fail("Unexpected exception: " + e.getMessage());
        }
    }

    @Test
    void testCreateAlarm() {
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmLogId(1L);

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "createAlarm", AlarmLog.class);
            method.setAccessible(true);
            method.invoke(alarmDetectionJob, alarmLog);
        } catch (Exception e) {
            fail("Unexpected exception: " + e.getMessage());
        }

        verify(alarmLogService, times(1)).save(any(AlarmLog.class));
        verify(alarmLogDetailsService, times(1)).addDetails(any(AlarmLogDetails.class));
    }

    @Test
    void testHandleUpgrade() {
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmLogId(1L);
        alarmLog.setLevel("1");

        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setName("Test Configuration");

        Date date = new Date();

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "handleUpgrade", AlarmLog.class, AlarmConfiguration.class, Date.class, String.class);
            method.setAccessible(true);
            method.invoke(alarmDetectionJob, alarmLog, alarmConfiguration, date, "rtem");
        } catch (Exception e) {
            fail("Unexpected exception: " + e.getMessage());
        }

        verify(alarmLogService, times(1)).updateById(any(AlarmLog.class));
        verify(alarmLogDetailsService, times(1)).sendEmail(any(AlarmLog.class), anyString(), anyList(), eq(false), anyString(), anyString(), any());
    }

    @Test
    void testCheckInProd() {
        DeviceMetricData data1 = new DeviceMetricData();
        data1.setLineInProd(1);
        data1.setDateTime(new Date());

        when(devRpcClient.queryDeviceMetrics(anyString(), any(DeviceMetricsQuery.class)))
                .thenReturn(Arrays.asList(data1));

        // 使用反射调用私有方法
        try {
            java.lang.reflect.Method method = AlarmDetectionJob.class.getDeclaredMethod(
                    "checkInProd", Date.class, Date.class);
            method.setAccessible(true);
            Boolean result = (Boolean) method.invoke(alarmDetectionJob, new Date(System.currentTimeMillis() - 10000), new Date());
            assertTrue(result);
        } catch (Exception e) {
            fail("Unexpected exception: " + e.getMessage());
        }
    }
}