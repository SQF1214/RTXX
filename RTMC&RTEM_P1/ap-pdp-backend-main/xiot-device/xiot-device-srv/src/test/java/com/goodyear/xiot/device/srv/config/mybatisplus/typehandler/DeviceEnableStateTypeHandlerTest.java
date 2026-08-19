package com.goodyear.xiot.device.srv.config.mybatisplus.typehandler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DeviceEnableStateTypeHandlerTest {

    @InjectMocks
    private DeviceEnableStateTypeHandler deviceEnableStateTypeHandler;

    @Test
    void testHandlerExists() {
        assertNotNull(deviceEnableStateTypeHandler);
    }
}