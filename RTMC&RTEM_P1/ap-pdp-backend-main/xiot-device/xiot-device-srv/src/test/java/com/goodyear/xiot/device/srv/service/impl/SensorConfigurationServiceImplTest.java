package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.mapper.SensorConfigurationMapper;
import com.goodyear.xiot.device.srv.service.impl.SensorConfigurationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SensorConfigurationServiceImplTest {

    @Mock
    private SensorConfigurationMapper sensorConfigurationMapper;

    @InjectMocks
    private SensorConfigurationServiceImpl sensorConfigurationService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        SensorConfigurationServiceImpl service = new SensorConfigurationServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        SensorConfigurationServiceImpl service = new SensorConfigurationServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof SensorConfigurationServiceImpl);
    }
}