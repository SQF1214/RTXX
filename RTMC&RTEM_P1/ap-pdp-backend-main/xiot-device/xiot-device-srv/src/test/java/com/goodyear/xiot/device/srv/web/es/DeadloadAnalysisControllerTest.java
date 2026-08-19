package com.goodyear.xiot.device.srv.web.es;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DeadloadAnalysisControllerTest {

    @InjectMocks
    private DeadloadAnalysisController deadloadAnalysisController;

    @Test
    void testControllerExists() {
        assertNotNull(deadloadAnalysisController);
    }
}