package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.XiotDevTag;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevTagServiceImplTest {

    @Mock
    private XiotDevPermsService xiotDevPermsService;

    @Mock
    private XiotDevTagMapper xiotDevTagMapper;

    @Mock
    private XiotDevTagRelMapper xiotDevTagRelMapper;

    @Mock
    private XiotDevDeviceService deviceService;

    @InjectMocks
    private XiotDevTagServiceImpl xiotDevTagService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        XiotDevTagServiceImpl service = new XiotDevTagServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        XiotDevTagServiceImpl service = new XiotDevTagServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof XiotDevTagServiceImpl);
    }
}