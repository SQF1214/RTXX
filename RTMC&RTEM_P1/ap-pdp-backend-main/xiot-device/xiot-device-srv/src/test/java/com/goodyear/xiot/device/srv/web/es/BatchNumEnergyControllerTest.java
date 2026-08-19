package com.goodyear.xiot.device.srv.web.es;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class BatchNumEnergyControllerTest {

    @InjectMocks
    private BatchNumEnergyController batchNumEnergyController;

    @Test
    void testControllerExists() {
        assertNotNull(batchNumEnergyController);
    }
}