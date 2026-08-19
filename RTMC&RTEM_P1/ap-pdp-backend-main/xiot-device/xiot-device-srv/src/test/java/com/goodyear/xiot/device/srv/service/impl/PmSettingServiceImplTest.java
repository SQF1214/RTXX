package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import com.goodyear.xiot.device.srv.mapper.PmSettingMapper;
import com.goodyear.xiot.device.srv.service.impl.PmSettingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PmSettingServiceImplTest {

    @Mock
    private PmSettingMapper pmSettingMapper;

    @InjectMocks
    private PmSettingServiceImpl pmSettingService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        PmSettingServiceImpl service = new PmSettingServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        PmSettingServiceImpl service = new PmSettingServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof PmSettingServiceImpl);
    }
}