package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.EnergyConsumption;
import com.goodyear.xiot.device.srv.mapper.EnergyConsumptionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnergyConsumptionServiceImplImproveCoverageTest {

    @InjectMocks
    private EnergyConsumptionServiceImpl energyConsumptionService;

    @Mock
    private EnergyConsumptionMapper energyConsumptionMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(energyConsumptionService, energyConsumptionMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testSaveEnergyConsumption() {
        // Given
        EnergyConsumption energyConsumption = new EnergyConsumption();
        energyConsumption.setId(1L);
        energyConsumption.setType("1");
        energyConsumption.setConsumption(100.0);
        energyConsumption.setCoefficient(1.2);

        when(energyConsumptionMapper.insert(energyConsumption)).thenReturn(1);

        // When
        boolean result = energyConsumptionService.save(energyConsumption);

        // Then
        assertTrue(result);
        verify(energyConsumptionMapper, times(1)).insert(energyConsumption);
    }

    @Test
    void testUpdateEnergyConsumption() {
        // Given
        EnergyConsumption energyConsumption = new EnergyConsumption();
        energyConsumption.setId(1L);
        energyConsumption.setType("1");
        energyConsumption.setConsumption(150.0);
        energyConsumption.setCoefficient(1.5);

        when(energyConsumptionMapper.updateById(energyConsumption)).thenReturn(1);

        // When
        boolean result = energyConsumptionService.updateById(energyConsumption);

        // Then
        assertTrue(result);
        verify(energyConsumptionMapper, times(1)).updateById(energyConsumption);
    }

    @Test
    void testGetEnergyConsumptionById() {
        // Given
        Long id = 1L;
        EnergyConsumption energyConsumption = new EnergyConsumption();
        energyConsumption.setId(id);
        energyConsumption.setType("1");
        energyConsumption.setConsumption(100.0);
        energyConsumption.setCoefficient(1.2);

        when(energyConsumptionMapper.selectById(id)).thenReturn(energyConsumption);

        // When
        EnergyConsumption result = energyConsumptionService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("1", result.getType());
        assertEquals(100.0, result.getConsumption());
        assertEquals(1.2, result.getCoefficient());
        verify(energyConsumptionMapper, times(1)).selectById(id);
    }

    @Test
    void testRemoveEnergyConsumptionById() {
        // Given
        Long id = 1L;
        when(energyConsumptionMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = energyConsumptionService.removeById(id);

        // Then
        assertTrue(result);
        verify(energyConsumptionMapper, times(1)).deleteById(id);
    }
}