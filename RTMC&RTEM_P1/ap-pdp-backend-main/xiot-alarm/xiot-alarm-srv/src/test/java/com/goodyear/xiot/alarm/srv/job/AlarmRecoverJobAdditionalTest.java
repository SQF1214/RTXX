package com.goodyear.xiot.alarm.srv.job;

import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.AlarmConfiguration;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.lang.reflect.Method;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmRecoverJobAdditionalTest {

    @InjectMocks
    private AlarmRecoverJob alarmRecoverJob;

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
    void testCompareValueGreaterThan() {
        assertTrue(AlarmRecoverJob.compareValue(5.0f, ">", 3.0f));
        assertFalse(AlarmRecoverJob.compareValue(3.0f, ">", 5.0f));
        assertFalse(AlarmRecoverJob.compareValue(3.0f, ">", 3.0f));
    }

    @Test
    void testCompareValueGreaterThanOrEqual() {
        assertTrue(AlarmRecoverJob.compareValue(5.0f, ">=", 3.0f));
        assertFalse(AlarmRecoverJob.compareValue(3.0f, ">=", 5.0f));
        assertTrue(AlarmRecoverJob.compareValue(3.0f, ">=", 3.0f));
    }

    @Test
    void testCompareValueEqual() {
        assertTrue(AlarmRecoverJob.compareValue(3.0f, "=", 3.0f));
        assertFalse(AlarmRecoverJob.compareValue(3.0f, "=", 5.0f));
    }

    @Test
    void testCompareValueLessThan() {
        assertTrue(AlarmRecoverJob.compareValue(3.0f, "<", 5.0f));
        assertFalse(AlarmRecoverJob.compareValue(5.0f, "<", 3.0f));
        assertFalse(AlarmRecoverJob.compareValue(3.0f, "<", 3.0f));
    }

    @Test
    void testCompareValueLessThanOrEqual() {
        assertTrue(AlarmRecoverJob.compareValue(3.0f, "<=", 5.0f));
        assertFalse(AlarmRecoverJob.compareValue(5.0f, "<=", 3.0f));
        assertTrue(AlarmRecoverJob.compareValue(3.0f, "<=", 3.0f));
    }

    @Test
    void testGetIndex() throws Exception {
        // 使用反射调用私有方法
        Method method = AlarmRecoverJob.class.getDeclaredMethod("getIndex", String.class);
        method.setAccessible(true);

        // 测试P-E开头的情况
        String result1 = (String) method.invoke(alarmRecoverJob, "P-E-123");
        assertEquals("device_metrics", result1);

        // 测试P-M-4-Temp开头的情况
        String result2 = (String) method.invoke(alarmRecoverJob, "P-M-4-Temp-123");
        assertEquals("es-mixer_metric", result2);

        // 测试其他情况
        String result3 = (String) method.invoke(alarmRecoverJob, "P-X-123");
        assertEquals("device_metrics_electricity", result3);
    }

    @Test
    void testGetTimeMinutesAgo() {
        Date now = new Date();
        Date result = AlarmRecoverJob.getTimeMinutesAgo(now, 30);
        assertNotNull(result);
        assertEquals(now.getTime() - 30 * 60 * 1000, result.getTime(), 1000); // 允许1秒误差
    }

    @Test
    void testGetTimeSecondsAgo() {
        Date now = new Date();
        Date result = AlarmRecoverJob.getTimeSecondsAgo(now, 1800); // 30分钟
        assertNotNull(result);
        assertEquals(now.getTime() - 1800 * 1000, result.getTime(), 1000); // 允许1秒误差
    }
}