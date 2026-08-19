package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import com.goodyear.xiot.device.srv.mapper.DataPointConfigurationMapper;
import com.goodyear.xiot.device.srv.service.impl.DataPointConfigurationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DataPointConfigurationServiceImplTest {

    @Mock
    private DataPointConfigurationMapper dataPointConfigurationMapper;

    @InjectMocks
    private DataPointConfigurationServiceImpl dataPointConfigurationService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        DataPointConfigurationServiceImpl service = new DataPointConfigurationServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        DataPointConfigurationServiceImpl service = new DataPointConfigurationServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof DataPointConfigurationServiceImpl);
    }
}