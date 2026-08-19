package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.EquipmentConfiguration;
import com.goodyear.xiot.device.srv.service.EquipmentConfigurationService;
import com.goodyear.xiot.device.srv.service.SensorConfigurationService;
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

class EquipmentConfigurationControllerTest {

    @Mock
    private EquipmentConfigurationService equipmentConfigurationService;

    @Mock
    private SensorConfigurationService sensorConfigurationService;

    @InjectMocks
    private EquipmentConfigurationController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetAllEquipmentConfigurations() {
        // Given
        Long current = 1L;
        Long size = 10L;
        String search = "test";
        Page<EquipmentConfiguration> page = new Page<>(current, size);
        when(equipmentConfigurationService.page(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

        // When
        R<Page<EquipmentConfiguration>> result = controller.getAllEquipmentConfigurations(current, size, search);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(page, result.getData());
        verify(equipmentConfigurationService, times(1)).page(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testGetEquipmentConfigurationById() {
        // Given
        Integer id = 1;
        EquipmentConfiguration configuration = new EquipmentConfiguration();
        configuration.setId(id);
        when(equipmentConfigurationService.getById(id)).thenReturn(configuration);

        // When
        R<EquipmentConfiguration> result = controller.getEquipmentConfigurationById(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(id, result.getData().getId());
        verify(equipmentConfigurationService, times(1)).getById(id);
    }

    @Test
    void testCreateEquipmentConfiguration() {
        // Given
        EquipmentConfiguration configuration = new EquipmentConfiguration();
        configuration.setSapFunctionalLocation("plant-mu-area-equip-part");
        configuration.setSubPartId("subpart1");
        when(equipmentConfigurationService.getOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(equipmentConfigurationService.save(any(EquipmentConfiguration.class))).thenReturn(true);

        // When
        R result = controller.createEquipmentConfiguration(configuration);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(equipmentConfigurationService, times(1)).getOne(any(LambdaQueryWrapper.class));
        verify(equipmentConfigurationService, times(1)).save(any(EquipmentConfiguration.class));
    }

    @Test
    void testUpdateEquipmentConfiguration() {
        // Given
        EquipmentConfiguration configuration = new EquipmentConfiguration();
        configuration.setId(1);
        configuration.setSapFunctionalLocation("plant-mu-area-equip-part");
        configuration.setSubPartId("subpart1");

        EquipmentConfiguration oldConfiguration = new EquipmentConfiguration();
        oldConfiguration.setId(1);
        oldConfiguration.setSubPartId("subpart1");

        when(equipmentConfigurationService.getById(1)).thenReturn(oldConfiguration);
        when(equipmentConfigurationService.getOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(equipmentConfigurationService.updateById(any(EquipmentConfiguration.class))).thenReturn(true);

        // When
        R result = controller.updateEquipmentConfiguration(configuration);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(equipmentConfigurationService, times(1)).getById(1);
        verify(equipmentConfigurationService, times(1)).updateById(any(EquipmentConfiguration.class));
    }

    @Test
    void testDeleteEquipmentConfiguration() {
        // Given
        Integer id = 1;
        EquipmentConfiguration configuration = new EquipmentConfiguration();
        configuration.setSubPartId("subpart1");
        when(equipmentConfigurationService.getById(id)).thenReturn(configuration);
        when(sensorConfigurationService.count(any(LambdaQueryWrapper.class))).thenReturn(0);
        when(equipmentConfigurationService.removeById(id)).thenReturn(true);

        // When
        R result = controller.deleteEquipmentConfiguration(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(equipmentConfigurationService, times(1)).getById(id);
        verify(sensorConfigurationService, times(1)).count(any(LambdaQueryWrapper.class));
        verify(equipmentConfigurationService, times(1)).removeById(id);
    }
}