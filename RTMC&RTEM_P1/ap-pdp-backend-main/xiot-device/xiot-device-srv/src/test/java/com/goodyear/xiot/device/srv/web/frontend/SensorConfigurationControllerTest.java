package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import com.goodyear.xiot.device.srv.entity.EquipmentConfiguration;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.mapper.SensorConfigurationMapper;
import com.goodyear.xiot.device.srv.service.DataPointConfigurationService;
import com.goodyear.xiot.device.srv.service.EquipmentConfigurationService;
import com.goodyear.xiot.device.srv.service.SensorConfigurationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SensorConfigurationControllerTest {

    @Mock
    private SensorConfigurationService sensorConfigurationService;

    @Mock
    private SensorConfigurationMapper sensorConfigurationMapper;

    @Mock
    private DataPointConfigurationService dataPointConfigurationService;

    @Mock
    private EquipmentConfigurationService equipmentConfigurationService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @InjectMocks
    private SensorConfigurationController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetAllSensorConfigurations() {
        // Given
        Long current = 1L;
        Long size = 10L;
        String search = "test";
        Page<SensorConfiguration> page = new Page<>(current, size);
        when(sensorConfigurationMapper.getAllSensorConfigurations(any(Page.class), anyString())).thenReturn(page);

        // When
        R<Page<SensorConfiguration>> result = controller.getAllSensorConfigurations(current, size, search);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(page, result.getData());
        verify(sensorConfigurationMapper, times(1)).getAllSensorConfigurations(any(Page.class), anyString());
    }

    @Test
    void testListBySubPartId() {
        // Given
        String subPartId = "subpart1";
        List<SensorConfiguration> configurations = new ArrayList<>();
        SensorConfiguration config = new SensorConfiguration();
        config.setSubPartId(subPartId);
        configurations.add(config);
        when(sensorConfigurationService.list(any(LambdaQueryWrapper.class))).thenReturn(configurations);

        // When
        R<List<SensorConfiguration>> result = controller.listBySubPartId(subPartId);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertFalse(result.getData().isEmpty());
        assertEquals(1, result.getData().size());
        assertEquals(subPartId, result.getData().get(0).getSubPartId());
        verify(sensorConfigurationService, times(1)).list(any(LambdaQueryWrapper.class));
    }

    @Test
    void testGetSensorConfigurationById() {
        // Given
        Integer id = 1;
        SensorConfiguration configuration = new SensorConfiguration();
        configuration.setId(id);
        when(sensorConfigurationService.getById(id)).thenReturn(configuration);

        // When
        R<SensorConfiguration> result = controller.getSensorConfigurationById(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(id, result.getData().getId());
        verify(sensorConfigurationService, times(1)).getById(id);
    }

    @Test
    void testCreateSensorConfiguration() {
        // Given
        SensorConfiguration configuration = new SensorConfiguration();
        configuration.setSensorId("sensor1");
        when(sensorConfigurationService.getOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(sensorConfigurationService.save(any(SensorConfiguration.class))).thenReturn(true);

        // When
        R result = controller.createSensorConfiguration(configuration);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(sensorConfigurationService, times(1)).getOne(any(LambdaQueryWrapper.class));
        verify(sensorConfigurationService, times(1)).save(any(SensorConfiguration.class));
    }

    @Test
    void testUpdateSensorConfiguration() {
        // Given
        SensorConfiguration configuration = new SensorConfiguration();
        configuration.setId(1);
        configuration.setSensorId("sensor1");

        SensorConfiguration oldConfiguration = new SensorConfiguration();
        oldConfiguration.setId(1);
        oldConfiguration.setSensorId("sensor1");

        when(sensorConfigurationService.getById(1)).thenReturn(oldConfiguration);
        when(sensorConfigurationService.updateById(any(SensorConfiguration.class))).thenReturn(true);

        // When
        R result = controller.updateSensorConfiguration(configuration);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(sensorConfigurationService, times(1)).getById(1);
        verify(sensorConfigurationService, times(1)).updateById(any(SensorConfiguration.class));
    }

    @Test
    void testDeleteSensorConfiguration() {
        // Given
        Integer id = 1;
        SensorConfiguration configuration = new SensorConfiguration();
        configuration.setSensorId("sensor1");
        when(sensorConfigurationService.getById(id)).thenReturn(configuration);
        when(dataPointConfigurationService.count(any(LambdaQueryWrapper.class))).thenReturn(0);
        when(sensorConfigurationService.removeById(id)).thenReturn(true);

        // When
        R result = controller.deleteSensorConfiguration(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(sensorConfigurationService, times(1)).getById(id);
        verify(dataPointConfigurationService, times(1)).count(any(LambdaQueryWrapper.class));
        verify(sensorConfigurationService, times(1)).removeById(id);
    }
}