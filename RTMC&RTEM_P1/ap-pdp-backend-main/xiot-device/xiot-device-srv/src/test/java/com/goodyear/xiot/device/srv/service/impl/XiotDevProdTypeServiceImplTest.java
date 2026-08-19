package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.XiotDevProdType;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdTypeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevProdTypeServiceImplTest {

    @Mock
    private XiotDevProdTypeMapper xiotDevProdTypeMapper;

    @InjectMocks
    private XiotDevProdTypeServiceImpl xiotDevProdTypeService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        XiotDevProdTypeServiceImpl service = new XiotDevProdTypeServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        XiotDevProdTypeServiceImpl service = new XiotDevProdTypeServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof XiotDevProdTypeServiceImpl);
    }
}