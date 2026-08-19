package com.goodyear.xiot.device.srv.base.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DevBaseControllerTest {

    @InjectMocks
    private DevBaseController devBaseController;

    @Test
    void testControllerExists() {
        assertNotNull(devBaseController);
    }
}