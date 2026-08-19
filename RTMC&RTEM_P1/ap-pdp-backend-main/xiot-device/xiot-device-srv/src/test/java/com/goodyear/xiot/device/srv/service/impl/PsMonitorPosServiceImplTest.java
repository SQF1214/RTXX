package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.srv.service.impl.PsMonitorPosServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PsMonitorPosServiceImplTest {

    @Mock
    private PsMonitorPosMapper psMonitorPosMapper;

    @Mock
    private PsMonitorRangeService rangeService;

    @Mock
    private XiotDevTagRelMapper tagRelMapper;

    @InjectMocks
    private PsMonitorPosServiceImpl psMonitorPosService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        PsMonitorPosServiceImpl service = new PsMonitorPosServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        PsMonitorPosServiceImpl service = new PsMonitorPosServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof PsMonitorPosServiceImpl);
    }
}