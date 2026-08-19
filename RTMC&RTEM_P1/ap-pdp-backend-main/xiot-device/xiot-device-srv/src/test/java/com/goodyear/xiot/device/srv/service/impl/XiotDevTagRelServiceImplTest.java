package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.XiotDevTagRel;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevTagRelServiceImplTest {

    @Mock
    private XiotDevTagRelMapper xiotDevTagRelMapper;

    @Mock
    private XiotDevTagMapper xiotDevTagMapper;

    @InjectMocks
    private XiotDevTagRelServiceImpl xiotDevTagRelService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        XiotDevTagRelServiceImpl service = new XiotDevTagRelServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        XiotDevTagRelServiceImpl service = new XiotDevTagRelServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof XiotDevTagRelServiceImpl);
    }
}