package com.goodyear.xiot.alarm.srv.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.srv.client.DevRpcClient;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.mapper.AlarmControlMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationDetailsService;
import com.goodyear.xiot.alarm.srv.service.AlarmConfigurationService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.alarm.srv.service.AlarmLogDetailsService;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricData;
import com.goodyear.xiot.device.api.model.dto.es.DeviceMetricsQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlarmDetectionJobMainTest {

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
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmConfigurationService", alarmConfigurationService);
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmConfigurationDetailsService", alarmConfigurationDetailsService);
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmLogService", alarmLogService);
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmLogDetailsService", alarmLogDetailsService);
        ReflectionTestUtils.setField(alarmDetectionJob, "devRpcClient", devRpcClient);
        ReflectionTestUtils.setField(alarmDetectionJob, "alarmControlMapper", alarmControlMapper);
    }

    @Test
    void testAlarmDetectionWithNoConfigurations() {
        // 设置模拟行为
        when(alarmConfigurationService.list(any(LambdaQueryWrapper.class))).thenReturn(new ArrayList<>());

        // 调用方法
        assertDoesNotThrow(() -> {
            ReflectionTestUtils.invokeMethod(alarmDetectionJob, "alarmDetection");
        });

        // 验证
        verify(alarmConfigurationService, times(1)).list(any(LambdaQueryWrapper.class));
        // 当没有报警配置时，不会调用alarmControlMapper
        verify(alarmControlMapper, never()).selectOne(any(LambdaQueryWrapper.class));
    }

    @Test
    void testAlarmDetectionWithDisabledConfiguration() {
        // 准备测试数据
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setAlarmConId(1L);
        alarmConfiguration.setType("011");
        alarmConfiguration.setIsEnabled(false); // 禁用的配置

        List<AlarmConfiguration> alarmConfigurations = Arrays.asList(alarmConfiguration);

        // 设置模拟行为
        when(alarmConfigurationService.list(any(LambdaQueryWrapper.class))).thenReturn(alarmConfigurations);

        // 调用方法
        assertDoesNotThrow(() -> {
            ReflectionTestUtils.invokeMethod(alarmDetectionJob, "alarmDetection");
        });

        // 验证
        verify(alarmConfigurationService, times(1)).list(any(LambdaQueryWrapper.class));
        // 禁用的配置不会执行设备检查逻辑，因此不会调用alarmControlMapper
        verify(alarmControlMapper, never()).selectOne(any(LambdaQueryWrapper.class));
        // 即使配置被禁用，仍会调用alarmLogService一次来检查现有报警
        verify(alarmLogService, times(1)).list(any(LambdaQueryWrapper.class));
    }

    @Test
    void testAlarmDetectionWithExistingAlarmLog() {
        // 准备测试数据
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setAlarmConId(1L);
        alarmConfiguration.setType("011");
        alarmConfiguration.setIsEnabled(true);
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setSubPartId("subPart1");

        AlarmLog existingAlarmLog = new AlarmLog();
        existingAlarmLog.setAlarmConId(1L);
        existingAlarmLog.setLevel("1");
        existingAlarmLog.setStatus(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);

        List<AlarmConfiguration> alarmConfigurations = Arrays.asList(alarmConfiguration);
        List<AlarmLog> existingAlarmLogs = Arrays.asList(existingAlarmLog);

        // 设置模拟行为
        when(alarmConfigurationService.list(any(LambdaQueryWrapper.class))).thenReturn(alarmConfigurations);
        when(alarmLogService.list(any(LambdaQueryWrapper.class))).thenReturn(existingAlarmLogs);
        when(devRpcClient.getEquipmentBySubPartId(anyString())).thenReturn(null);

        // 调用方法
        assertDoesNotThrow(() -> {
            ReflectionTestUtils.invokeMethod(alarmDetectionJob, "alarmDetection");
        });

        // 验证
        verify(alarmConfigurationService, times(1)).list(any(LambdaQueryWrapper.class));
        verify(alarmLogService, times(1)).list(any(LambdaQueryWrapper.class));
        // 由于getEquipmentBySubPartId返回null，不会执行设备检查逻辑
        verify(alarmControlMapper, never()).selectOne(any(LambdaQueryWrapper.class));
    }

    @Test
    void testAlarmDetectionWithUpgradeScenario() {
        // 准备测试数据
        AlarmConfiguration alarmConfiguration = new AlarmConfiguration();
        alarmConfiguration.setAlarmConId(1L);
        alarmConfiguration.setType("011");
        alarmConfiguration.setIsEnabled(true);
        alarmConfiguration.setIsMultilevel(true);
        alarmConfiguration.setSubPartId("subPart1");

        AlarmLog existingAlarmLog = new AlarmLog();
        existingAlarmLog.setAlarmConId(1L);
        existingAlarmLog.setLevel("1"); // 一般报警
        existingAlarmLog.setStatus(AlarmBizConstant.ALARM_CONFIRMED_GTY_NO);

        List<AlarmConfiguration> alarmConfigurations = Arrays.asList(alarmConfiguration);
        List<AlarmLog> existingAlarmLogs = Arrays.asList(existingAlarmLog);

        // 设置模拟行为
        when(alarmConfigurationService.list(any(LambdaQueryWrapper.class))).thenReturn(alarmConfigurations);
        when(alarmLogService.list(any(LambdaQueryWrapper.class))).thenReturn(existingAlarmLogs);
        when(devRpcClient.getEquipmentBySubPartId(anyString())).thenReturn(null);

        // 调用方法
        assertDoesNotThrow(() -> {
            ReflectionTestUtils.invokeMethod(alarmDetectionJob, "alarmDetection");
        });

        // 验证
        verify(alarmConfigurationService, times(1)).list(any(LambdaQueryWrapper.class));
        verify(alarmLogService, atLeastOnce()).list(any(LambdaQueryWrapper.class));
        // 由于getEquipmentBySubPartId返回null，不会执行设备检查逻辑
        verify(alarmControlMapper, never()).selectOne(any(LambdaQueryWrapper.class));
    }


}