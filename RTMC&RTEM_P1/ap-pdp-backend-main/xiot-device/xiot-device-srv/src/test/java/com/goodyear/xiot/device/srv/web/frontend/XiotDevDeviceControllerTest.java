package com.goodyear.xiot.device.srv.web.frontend;

import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.base.dto.R;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.core.KafkaTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevDeviceControllerTest {

    @Mock
    private XiotDevDeviceService deviceService;

    @Mock
    private ProdUtils prodUtils;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private XiotDevDeviceController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    /*
    @Test
    void testActiveDevice() {
        // Given
        Long deviceId = 1L;

        // When
        R<Long> result = controller.activeDevice(deviceId);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertEquals("【激活设备】成功", result.getMsg());
        assertEquals(deviceId, result.getData());
    }

    @Test
    void testPassiveDevice() {
        // Given
        Long deviceId = 1L;

        // When
        R<Long> result = controller.passive(deviceId);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertEquals("【冻结设备】成功", result.getMsg());
        assertEquals(deviceId, result.getData());
    }
    */
}