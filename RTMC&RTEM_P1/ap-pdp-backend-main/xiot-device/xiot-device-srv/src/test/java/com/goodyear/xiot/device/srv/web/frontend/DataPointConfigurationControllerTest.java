package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import com.goodyear.xiot.device.srv.service.DataPointConfigurationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DataPointConfigurationControllerTest {

    @Mock
    private DataPointConfigurationService dataPointConfigurationService;

    @InjectMocks
    private DataPointConfigurationController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetAllDataPointConfigurations() {
        // Given
        Long current = 1L;
        Long size = 10L;
        String search = "test";
        Page<DataPointConfiguration> page = new Page<>(current, size);
        when(dataPointConfigurationService.page(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

        // When
        R<Page<DataPointConfiguration>> result = controller.getAllDataPointConfigurations(current, size, search);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(page, result.getData());
        verify(dataPointConfigurationService, times(1)).page(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testListBySensorId() {
        // Given
        String sensorId = "sensor1";
        List<DataPointConfiguration> configurations = new ArrayList<>();
        DataPointConfiguration config = new DataPointConfiguration();
        config.setSensorId(sensorId);
        configurations.add(config);
        
        when(dataPointConfigurationService.list(any(LambdaQueryWrapper.class))).thenReturn(configurations);

        // When
        R<List<DataPointConfiguration>> result = controller.listBySensorId(sensorId);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertFalse(result.getData().isEmpty());
        assertEquals(1, result.getData().size());
        assertEquals(sensorId, result.getData().get(0).getSensorId());
        verify(dataPointConfigurationService, times(1)).list(any(LambdaQueryWrapper.class));
    }

    @Test
    void testGetDataPointConfigurationById() {
        // Given
        Integer id = 1;
        DataPointConfiguration configuration = new DataPointConfiguration();
        configuration.setId(id);
        when(dataPointConfigurationService.getById(id)).thenReturn(configuration);

        // When
        R<DataPointConfiguration> result = controller.getDataPointConfigurationById(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(id, result.getData().getId());
        verify(dataPointConfigurationService, times(1)).getById(id);
    }

    @Test
    void testCreateDataPointConfiguration() {
        // Given
        DataPointConfiguration configuration = new DataPointConfiguration();
        configuration.setDataPointId("point1");
        when(dataPointConfigurationService.getOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(dataPointConfigurationService.save(any(DataPointConfiguration.class))).thenReturn(true);

        // When
        R result = controller.createDataPointConfiguration(configuration);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(dataPointConfigurationService, times(1)).getOne(any(LambdaQueryWrapper.class));
        verify(dataPointConfigurationService, times(1)).save(any(DataPointConfiguration.class));
    }

    @Test
    void testUpdateDataPointConfiguration() {
        // Given
        DataPointConfiguration configuration = new DataPointConfiguration();
        configuration.setId(1);
        configuration.setDataPointId("point1");
        when(dataPointConfigurationService.getOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(dataPointConfigurationService.updateById(any(DataPointConfiguration.class))).thenReturn(true);

        // When
        R result = controller.updateDataPointConfiguration(configuration);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(dataPointConfigurationService, times(1)).getOne(any(LambdaQueryWrapper.class));
        verify(dataPointConfigurationService, times(1)).updateById(any(DataPointConfiguration.class));
    }

    @Test
    void testDeleteDataPointConfiguration() {
        // Given
        Integer id = 1;
        when(dataPointConfigurationService.removeById(id)).thenReturn(true);

        // When
        R result = controller.deleteDataPointConfiguration(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(dataPointConfigurationService, times(1)).removeById(id);
    }
}