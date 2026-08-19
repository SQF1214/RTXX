package com.goodyear.xiot.device.srv.config.mybatisplus.typehandler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TrueOrFalseTypeHandlerTest {

    @InjectMocks
    private TrueOrFalseTypeHandler trueOrFalseTypeHandler;

    @Test
    void testHandlerExists() {
        assertNotNull(trueOrFalseTypeHandler);
    }
}