package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.EnergyConsumption;
import com.goodyear.xiot.device.srv.mapper.EnergyConsumptionMapper;
import com.goodyear.xiot.device.srv.service.impl.EnergyConsumptionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnergyConsumptionServiceImplTest {

    @Mock
    private EnergyConsumptionMapper energyConsumptionMapper;

    @InjectMocks
    private EnergyConsumptionServiceImpl energyConsumptionService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        EnergyConsumptionServiceImpl service = new EnergyConsumptionServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        EnergyConsumptionServiceImpl service = new EnergyConsumptionServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof EnergyConsumptionServiceImpl);
    }
}