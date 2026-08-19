package com.goodyear.xiot.alarm.srv.job;

import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfiguration;
import com.goodyear.xiot.alarm.srv.entity.AlarmControl;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.models.CollectFaultsModel;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmDetectionJobAdditionalTest {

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
    void testFindLongDurationSegmentsWithMultipleElements() throws Exception {
        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod("findLongDurationSegments", List.class, Long.class, String.class);
        method.setAccessible(true);

        // 创建测试数据
        List<DeviceMetricData> list = new ArrayList<>();
        Date now = new Date();
        
        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("test1");
        data1.setDateTime(new Date(now.getTime() - 10 * 60 * 1000)); // 10分钟前
        list.add(data1);
        
        DeviceMetricData data2 = new DeviceMetricData();
        data2.setValue("test1");
        data2.setDateTime(new Date(now.getTime() - 5 * 60 * 1000)); // 5分钟前
        list.add(data2);
        
        DeviceMetricData data3 = new DeviceMetricData();
        data3.setValue("test2");
        data3.setDateTime(now);
        list.add(data3);

        // 测试持续时间超过5分钟的情况
        CollectFaultsModel result = (CollectFaultsModel) method.invoke(alarmDetectionJob, list, 5L, "rtem");
        assertNotNull(result);
        assertEquals("test1", result.getValue());
        assertEquals(data2.getDateTime(), result.getLastTime());
    }

    @Test
    void testFindLongDurationSegmentsWithDurationLessThanThreshold() throws Exception {
        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod("findLongDurationSegments", List.class, Long.class, String.class);
        method.setAccessible(true);

        // 创建测试数据
        List<DeviceMetricData> list = new ArrayList<>();
        Date now = new Date();
        
        DeviceMetricData data1 = new DeviceMetricData();
        data1.setValue("test1");
        data1.setDateTime(new Date(now.getTime() - 3 * 60 * 1000)); // 3分钟前
        list.add(data1);
        
        DeviceMetricData data2 = new DeviceMetricData();
        data2.setValue("test1");
        data2.setDateTime(new Date(now.getTime() - 1 * 60 * 1000)); // 1分钟前
        list.add(data2);

        // 测试持续时间小于阈值的情况
        CollectFaultsModel result = (CollectFaultsModel) method.invoke(alarmDetectionJob, list, 5L, "rtem");
        assertNull(result);
    }

    @Test
    void testCompareValueGreaterThan() {
        assertTrue(AlarmDetectionJob.compareValue(5.0f, ">", 3.0f));
        assertFalse(AlarmDetectionJob.compareValue(3.0f, ">", 5.0f));
        assertFalse(AlarmDetectionJob.compareValue(3.0f, ">", 3.0f));
    }

    @Test
    void testCompareValueGreaterThanOrEqual() {
        assertTrue(AlarmDetectionJob.compareValue(5.0f, ">=", 3.0f));
        assertFalse(AlarmDetectionJob.compareValue(3.0f, ">=", 5.0f));
        assertTrue(AlarmDetectionJob.compareValue(3.0f, ">=", 3.0f));
    }

    @Test
    void testCompareValueEqual() {
        assertTrue(AlarmDetectionJob.compareValue(3.0f, "=", 3.0f));
        assertFalse(AlarmDetectionJob.compareValue(3.0f, "=", 5.0f));
    }

    @Test
    void testCompareValueLessThan() {
        assertTrue(AlarmDetectionJob.compareValue(3.0f, "<", 5.0f));
        assertFalse(AlarmDetectionJob.compareValue(5.0f, "<", 3.0f));
        assertFalse(AlarmDetectionJob.compareValue(3.0f, "<", 3.0f));
    }

    @Test
    void testCompareValueLessThanOrEqual() {
        assertTrue(AlarmDetectionJob.compareValue(3.0f, "<=", 5.0f));
        assertFalse(AlarmDetectionJob.compareValue(5.0f, "<=", 3.0f));
        assertTrue(AlarmDetectionJob.compareValue(3.0f, "<=", 3.0f));
    }

    @Test
    void testGetIndex() throws Exception {
        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod("getIndex", String.class);
        method.setAccessible(true);

        // 测试P-E开头的情况
        String result1 = (String) method.invoke(alarmDetectionJob, "P-E-123");
        assertEquals("device_metrics", result1);

        // 测试P-M-4-Temp开头的情况
        String result2 = (String) method.invoke(alarmDetectionJob, "P-M-4-Temp-123");
        assertEquals("es-mixer_metric", result2);

        // 测试其他情况
        String result3 = (String) method.invoke(alarmDetectionJob, "P-X-123");
        assertEquals("device_metrics_electricity", result3);
    }

    @Test
    void testGetBusinessType() throws Exception {
        // 使用反射调用私有方法
        Method method = AlarmDetectionJob.class.getDeclaredMethod("getBusinessType", String.class);
        method.setAccessible(true);

        // 测试P-E开头的情况
        String result1 = (String) method.invoke(alarmDetectionJob, "P-E-123");
        assertEquals("rtmc", result1);

        // 测试其他情况
        String result2 = (String) method.invoke(alarmDetectionJob, "P-X-123");
        assertEquals("rtem", result2);
    }

    @Test
    void testGetTimeMinutesAgo() {
        Date now = new Date();
        Date result = AlarmDetectionJob.getTimeMinutesAgo(now, 30);
        assertNotNull(result);
        assertEquals(now.getTime() - 30 * 60 * 1000, result.getTime(), 1000); // 允许1秒误差
    }
}