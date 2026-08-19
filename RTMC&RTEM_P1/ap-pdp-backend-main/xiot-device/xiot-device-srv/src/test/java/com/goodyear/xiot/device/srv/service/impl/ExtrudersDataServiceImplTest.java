package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.ExtruderData;
import com.goodyear.xiot.device.srv.mapper.ExtruderDataMapper;
import com.goodyear.xiot.device.srv.service.impl.ExtrudersDataServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExtrudersDataServiceImplTest {

    @Mock
    private ExtruderDataMapper extruderDataMapper;

    @InjectMocks
    private ExtrudersDataServiceImpl extrudersDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        ExtrudersDataServiceImpl service = new ExtrudersDataServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        ExtrudersDataServiceImpl service = new ExtrudersDataServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof ExtrudersDataServiceImpl);
    }
}