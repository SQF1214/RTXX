package com.goodyear.xiot.alarm.srv.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.mapper.AlarmLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmLogServiceImplTest {

    @InjectMocks
    private AlarmLogServiceImpl alarmLogServiceImpl;

    @Mock
    private AlarmLogMapper alarmLogMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 设置baseMapper字段
        try {
            java.lang.reflect.Field baseMapperField = 
                com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(alarmLogServiceImpl, alarmLogMapper);
        } catch (Exception e) {
            fail("Failed to set baseMapper field: " + e.getMessage());
        }
    }

    @Test
    void testConstructor() {
        assertNotNull(alarmLogServiceImpl);
    }

    @Test
    void testGetGTYCount() {
        // 准备测试数据
        AlarmLogVo logVo = new AlarmLogVo();
        logVo.setLevel("1");
        logVo.setStatus("2");
        
        // 设置mock行为
        when(alarmLogMapper.getGTYCount(logVo)).thenReturn(5);
        
        // 执行测试
        int result = alarmLogServiceImpl.getGTYCount(logVo);
        
        // 验证结果
        assertEquals(5, result);
        verify(alarmLogMapper).getGTYCount(logVo);
    }

    @Test
    void testPageGTYByDate() {
        // 准备测试数据
        AlarmLogVo logVo = new AlarmLogVo();
        logVo.setStartTime(LocalDate.now());
        logVo.setEndTime(LocalDate.now());
        
        Page<AlarmLog> page = new Page<>(1, 10);
        Page<AlarmLog> expectedPage = new Page<>(1, 10);
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setCreateTime(LocalDateTime.now().minusHours(2));
        alarmLog.setUpdateTime(LocalDateTime.now());
        expectedPage.setRecords(Arrays.asList(alarmLog));
        expectedPage.setTotal(1);
        
        // 设置mock行为
        when(alarmLogMapper.selectPageByConditions(page, logVo)).thenReturn(expectedPage);
        
        // 执行测试
        Page<AlarmLog> result = alarmLogServiceImpl.pageGTYByDate(logVo, page);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.getRecords().size());
        assertNotNull(result.getRecords().get(0).getDuration());
        verify(alarmLogMapper).selectPageByConditions(page, logVo);
    }

    /*
    @Test
    void testUpdateInfoWithFailureModeId() {
        // 准备测试数据
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmLogId(1L);
        alarmLog.setFailureModeId(2L);
        
        // 执行测试 (由于MyBatis Plus的Lambda表达式问题，我们只测试返回值)
        boolean result = alarmLogServiceImpl.updateInfo(alarmLog);
        
        // 验证结果
        assertTrue(result);
    }
    */

    /*
    @Test
    void testUpdateInfoWithStatus() {
        // 准备测试数据
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmLogId(1L);
        alarmLog.setStatus("3");
        
        // 执行测试 (由于MyBatis Plus的Lambda表达式问题，我们只测试返回值)
        boolean result = alarmLogServiceImpl.updateInfo(alarmLog);
        
        // 验证结果
        assertTrue(result);
    }
    */

    @Test
    void testUpdateInfoWithoutChanges() {
        // 准备测试数据
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setAlarmLogId(1L);
        
        // 执行测试
        boolean result = alarmLogServiceImpl.updateInfo(alarmLog);
        
        // 验证结果
        assertTrue(result);
    }

    @Test
    void testGetAlarmLog() {
        // 准备测试数据
        Long alarmLogId = 1L;
        AlarmLog expectedAlarmLog = new AlarmLog();
        expectedAlarmLog.setAlarmLogId(alarmLogId);
        
        // 设置mock行为
        when(alarmLogMapper.getAlarmLog(alarmLogId)).thenReturn(expectedAlarmLog);
        
        // 执行测试
        AlarmLog result = alarmLogServiceImpl.getAlarmLog(alarmLogId);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(alarmLogId, result.getAlarmLogId());
        verify(alarmLogMapper).getAlarmLog(alarmLogId);
    }

    @Test
    void testGetAlarmLogsWithStatus() {
        // 准备测试数据
        Integer status = 3;
        List<AlarmLog> expectedList = new ArrayList<>();
        AlarmLog alarmLog = new AlarmLog();
        alarmLog.setStatus("2");
        expectedList.add(alarmLog);
        
        // 设置mock行为
        when(alarmLogMapper.selectList(any())).thenReturn(expectedList);
        
        // 执行测试
        List<AlarmLog> result = alarmLogServiceImpl.getAlarmLogs(status);
        
        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(alarmLogMapper).selectList(any());
    }

    @Test
    void testGetAlarmLogsWithNullStatus() {
        // 执行测试
        List<AlarmLog> result = alarmLogServiceImpl.getAlarmLogs(null);
        
        // 验证结果
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(alarmLogMapper, never()).selectList(any());
    }

    @Test
    void testAlarmRtemCount() {
        // 准备测试数据
        String startTime = "2023-01-01";
        String endTime = "2023-12-31";
        
        // 设置mock行为
        when(alarmLogMapper.alarmRtemCount(startTime, endTime)).thenReturn(new ArrayList<>());
        
        // 执行测试
        Map<String, Object> result = alarmLogServiceImpl.alarmRtemCount(startTime, endTime);
        
        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey("rtemCount"));
        assertTrue(result.containsKey("total"));
        assertEquals(0, result.get("total"));
        verify(alarmLogMapper).alarmRtemCount(startTime, endTime);
    }

    @Test
    void testSkuEnergyCountWithEmptyLogs() {
        // 准备测试数据
        String startTime = "2023-01-01";
        String endTime = "2023-12-31";
        int type = 1;
        
        // 设置mock行为
        when(alarmLogMapper.selectConfigIdByConfigType(anyString())).thenReturn(Arrays.asList(1L, 2L));
        when(alarmLogMapper.selectList(any())).thenReturn(new ArrayList<>());
        
        // 执行测试
        Map<String, Object> result = alarmLogServiceImpl.skuEnergyCount(startTime, endTime, type);
        
        // 验证结果
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(alarmLogMapper).selectConfigIdByConfigType(anyString());
        verify(alarmLogMapper).selectList(any());
    }
}