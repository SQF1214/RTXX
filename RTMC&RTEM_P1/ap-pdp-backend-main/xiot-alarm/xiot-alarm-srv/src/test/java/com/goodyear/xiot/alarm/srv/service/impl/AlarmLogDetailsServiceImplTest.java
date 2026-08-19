package com.goodyear.xiot.alarm.srv.service.impl;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.client.SystemRpcClient;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.entity.AlarmLogDetails;
import com.goodyear.xiot.alarm.srv.mapper.AlarmLogDetailsMapper;
import com.goodyear.xiot.alarm.srv.service.*;
import com.goodyear.xiot.base.dto.AlarmInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmLogDetailsServiceImplTest {

    @InjectMocks
    private AlarmLogDetailsServiceImpl alarmLogDetailsServiceImpl;

    @Mock
    private AlarmLogDetailsMapper alarmLogDetailsMapper;

    @Mock
    private AlarmLogService alarmLogService;

    @Mock
    private AlarmConfigurationService alarmConfigurationService;

    @Mock
    private AlarmConfigurationDetailsService alarmConfigurationDetailsService;

    @Mock
    private AlarmNoticeConfigurationService alarmNoticeConfigurationService;

    @Mock
    private AlarmNoticeConfigurationDetailsService alarmNoticeConfigurationDetailsService;

    @Mock
    private SystemRpcClient systemRpcClient;

    @Mock
    private DevRpcClient devRpcClient;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 设置baseMapper字段
        try {
            java.lang.reflect.Field baseMapperField = 
                com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(alarmLogDetailsServiceImpl, alarmLogDetailsMapper);
        } catch (Exception e) {
            fail("Failed to set baseMapper field: " + e.getMessage());
        }
    }

    @Test
    void testConstructor() {
        assertNotNull(alarmLogDetailsServiceImpl);
    }

    @Test
    void testDetailGTYWithEmptyList() {
        Long alarmLogId = 1L;
        when(alarmLogDetailsMapper.selectListById(alarmLogId)).thenReturn(null);

        List<AlarmLogDetails> result = alarmLogDetailsServiceImpl.detailGTY(alarmLogId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(alarmLogDetailsMapper).selectListById(alarmLogId);
    }

    @Test
    void testDetailGTYWithValidList() {
        Long alarmLogId = 1L;
        
        AlarmLogDetails detail1 = new AlarmLogDetails();
        detail1.setProcess(1);
        detail1.setCreateTime(LocalDateTime.now());
        detail1.setPictureUrl("[{\"url\":\"test.jpg\"}]");
        
        AlarmLogDetails detail2 = new AlarmLogDetails();
        detail2.setProcess(2);
        detail2.setCreateTime(LocalDateTime.now().plusMinutes(5));
        
        List<AlarmLogDetails> details = Arrays.asList(detail1, detail2);
        when(alarmLogDetailsMapper.selectListById(alarmLogId)).thenReturn(details);

        List<AlarmLogDetails> result = alarmLogDetailsServiceImpl.detailGTY(alarmLogId);

        assertNotNull(result);
        assertEquals(2, result.size());
        verify(alarmLogDetailsMapper).selectListById(alarmLogId);
    }

    @Test
    void testDetailGTYWithInvalidPictureUrl() {
        Long alarmLogId = 1L;
        
        AlarmLogDetails detail = new AlarmLogDetails();
        detail.setProcess(1);
        detail.setPictureUrl("invalid_json");
        
        List<AlarmLogDetails> details = Arrays.asList(detail);
        when(alarmLogDetailsMapper.selectListById(alarmLogId)).thenReturn(details);

        List<AlarmLogDetails> result = alarmLogDetailsServiceImpl.detailGTY(alarmLogId);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertNotNull(result.get(0).getPictureUrlList());
        assertTrue(result.get(0).getPictureUrlList().isEmpty());
    }

    @Test
    void testGetTimeMinutesAgo() {
        Date now = new Date();
        Date result = AlarmLogDetailsServiceImpl.getTimeMinutesAgo(now, 30);
        assertNotNull(result);
        assertTrue(result.before(now));
    }

    @Test
    void testBuildInfoWithDuration() {
        Long alarmLogId = 1L;
        Integer duration = 120; // 2 hours
        
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmLogId(alarmLogId);
        alarmLog.setLevel("1");
        when(alarmLogService.getAlarmLog(alarmLogId)).thenReturn(alarmLog);
        
        when(alarmLogDetailsMapper.selectListById(alarmLogId)).thenReturn(new ArrayList<>());

        AlarmInfo result = alarmLogDetailsServiceImpl.buildInfo(alarmLogId, duration);

        assertNotNull(result);
        assertEquals("2小时", result.getDuration());
    }

    @Test
    void testBuildInfoWithDurationLessThanHour() {
        Long alarmLogId = 1L;
        Integer duration = 30; // 30 minutes
        
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmLogId(alarmLogId);
        alarmLog.setLevel("2");
        when(alarmLogService.getAlarmLog(alarmLogId)).thenReturn(alarmLog);
        
        when(alarmLogDetailsMapper.selectListById(alarmLogId)).thenReturn(new ArrayList<>());

        AlarmInfo result = alarmLogDetailsServiceImpl.buildInfo(alarmLogId, duration);

        assertNotNull(result);
        assertEquals("30分钟", result.getDuration());
    }

    @Test
    void testUpdateDetailsWithNoChanges() {
        AlarmLogDetails logDetails = new AlarmLogDetails();
        logDetails.setId(1L);

        boolean result = alarmLogDetailsServiceImpl.updateDetails(logDetails);

        assertTrue(result);
    }
}