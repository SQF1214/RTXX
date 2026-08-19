package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import com.goodyear.xiot.device.srv.mapper.SkuAvgEnergyTableMapper;
import com.goodyear.xiot.device.srv.service.impl.SkuAvgEnergyTableServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SkuAvgEnergyTableServiceImplTest {

    @Mock
    private SkuAvgEnergyTableMapper skuAvgEnergyTableMapper;

    @InjectMocks
    private SkuAvgEnergyTableServiceImpl skuAvgEnergyTableService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        SkuAvgEnergyTableServiceImpl service = new SkuAvgEnergyTableServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        SkuAvgEnergyTableServiceImpl service = new SkuAvgEnergyTableServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof SkuAvgEnergyTableServiceImpl);
    }
}