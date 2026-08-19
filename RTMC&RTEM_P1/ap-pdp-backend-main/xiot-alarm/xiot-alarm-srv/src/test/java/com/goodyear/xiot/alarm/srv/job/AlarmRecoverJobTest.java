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

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmRecoverJobTest {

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
    void testConstructor() {
        assertNotNull(alarmRecoverJob);
    }

    @Test
    void testGetTimeMinutesAgo() {
        Date now = new Date();
        Date result = AlarmRecoverJob.getTimeMinutesAgo(now, 30);
        assertNotNull(result);
        assertTrue(result.before(now));
    }

    @Test
    void testGetTimeSecondsAgo() {
        Date now = new Date();
        Date result = AlarmRecoverJob.getTimeSecondsAgo(now, 1800); // 30 minutes in seconds
        assertNotNull(result);
        assertTrue(result.before(now));
    }

    @Test
    void testCompareValue() {
        assertTrue(AlarmRecoverJob.compareValue(5.0f, ">", 3.0f));
        assertTrue(AlarmRecoverJob.compareValue(3.0f, ">=", 3.0f));
        assertTrue(AlarmRecoverJob.compareValue(3.0f, "=", 3.0f));
        assertTrue(AlarmRecoverJob.compareValue(2.0f, "<", 3.0f));
        assertTrue(AlarmRecoverJob.compareValue(3.0f, "<=", 3.0f));
        assertFalse(AlarmRecoverJob.compareValue(2.0f, ">", 3.0f));
    }

    @Test
    void testGetIndex() {
        try {
            // 使用反射调用私有方法
            java.lang.reflect.Method method = AlarmRecoverJob.class.getDeclaredMethod("getIndex", String.class);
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
        } catch (Exception e) {
            fail("调用方法时发生异常: " + e.getMessage());
        }
    }
}