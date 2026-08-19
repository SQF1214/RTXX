package com.goodyear.xiot.alarm.srv.job;

import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmRepeatedNoticeJobTest {

    @InjectMocks
    private AlarmRepeatedNoticeJob alarmRepeatedNoticeJob;

    @Mock
    private AlarmLogService alarmLogService;
    
    @Mock
    private AlarmLogDetailsService alarmLogDetailsService;
    
    @Mock
    private AlarmConfigurationService alarmConfigurationService;
    
    @Mock
    private AlarmConfigurationDetailsService alarmConfigurationDetailsService;
    
    @Mock
    private StringRedisTemplate redisTemplate;
    
    @Mock
    private DevRpcClient devRpcClient;
    
    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testConstructor() {
        assertNotNull(alarmRepeatedNoticeJob);
    }

    @Test
    void testGetBusinessType() {
        try {
            // 使用反射调用私有方法
            java.lang.reflect.Method method = AlarmRepeatedNoticeJob.class.getDeclaredMethod("getBusinessType", String.class);
            method.setAccessible(true);

            // 测试P-E开头的情况
            String result1 = (String) method.invoke(alarmRepeatedNoticeJob, "P-E-123");
            assertEquals("rtmc", result1);

            // 测试其他情况
            String result2 = (String) method.invoke(alarmRepeatedNoticeJob, "P-X-123");
            assertEquals("rtem", result2);
        } catch (Exception e) {
            fail("调用方法时发生异常: " + e.getMessage());
        }
    }
}