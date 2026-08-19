package com.goodyear.xiot.device.srv.web.es;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class SkuEnergyAnalysisControllerTest {

    @InjectMocks
    private SkuEnergyAnalysisController skuEnergyAnalysisController;

    @Test
    void testControllerExists() {
        assertNotNull(skuEnergyAnalysisController);
    }
}