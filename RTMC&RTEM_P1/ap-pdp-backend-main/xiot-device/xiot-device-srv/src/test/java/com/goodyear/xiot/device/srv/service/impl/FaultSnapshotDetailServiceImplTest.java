package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.mapper.FaultSnapshotDetailMapper;
import com.goodyear.xiot.device.srv.service.impl.FaultSnapshotDetailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FaultSnapshotDetailServiceImplTest {

    @Mock
    private FaultSnapshotDetailMapper faultSnapshotDetailMapper;

    @InjectMocks
    private FaultSnapshotDetailServiceImpl faultSnapshotDetailService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        FaultSnapshotDetailServiceImpl service = new FaultSnapshotDetailServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        FaultSnapshotDetailServiceImpl service = new FaultSnapshotDetailServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof FaultSnapshotDetailServiceImpl);
    }
}