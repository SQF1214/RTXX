package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.mapper.PsMonitorRangeMapper;
import com.goodyear.xiot.device.srv.service.impl.PsMonitorRangeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PsMonitorRangeServiceImplTest {

    @Mock
    private PsMonitorRangeMapper psMonitorRangeMapper;

    @InjectMocks
    private PsMonitorRangeServiceImpl psMonitorRangeService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        PsMonitorRangeServiceImpl service = new PsMonitorRangeServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        PsMonitorRangeServiceImpl service = new PsMonitorRangeServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof PsMonitorRangeServiceImpl);
    }
}