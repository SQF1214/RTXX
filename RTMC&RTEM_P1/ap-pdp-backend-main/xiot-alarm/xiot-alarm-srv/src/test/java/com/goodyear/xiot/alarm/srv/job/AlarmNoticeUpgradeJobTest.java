package com.goodyear.xiot.alarm.srv.job;

import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.service.AlarmNoticeConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmNoticeConfigurationService;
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

class AlarmNoticeUpgradeJobTest {

    @InjectMocks
    private AlarmNoticeUpgradeJob alarmNoticeUpgradeJob;

    @Mock
    private AlarmLogService alarmLogService;
    
    @Mock
    private AlarmLogDetailsService alarmLogDetailsService;
    
    @Mock
    private AlarmConfigurationService alarmConfigurationService;
    
    @Mock
    private AlarmNoticeConfigurationService alarmNoticeConfigurationService;
    
    @Mock
    private AlarmNoticeConfigurationDetailsService alarmNoticeConfigurationDetailsService;
    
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
        assertNotNull(alarmNoticeUpgradeJob);
    }
}