package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdMapper;
import com.goodyear.xiot.device.srv.service.XiotDevProdModelService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.XiotDevTagRelService;
import com.goodyear.xiot.device.srv.emq.service.MqttUserService;
import com.goodyear.xiot.device.srv.service.XiotDevProdTypeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevProdServiceImplTest {

    @Mock
    private XiotDevProdMapper prodMapper;

    @Mock
    private XiotDevProdModelService prodModelService;

    @Mock
    private XiotDevPermsService permsService;

    @Mock
    private XiotDevDeviceMapper devDeviceMapper;

    @Mock
    private XiotDevTagRelService tagRelService;

    @Mock
    private MqttUserService mqttUserService;

    @Mock
    private XiotDevProdTypeService prodTypeService;

    @InjectMocks
    private XiotDevProdServiceImpl prodService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Then
        assertNotNull(prodService);
        assertTrue(prodService instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Then
        assertTrue(prodService instanceof ServiceImpl);
    }
}