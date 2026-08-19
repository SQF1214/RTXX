package com.goodyear.xiot.device.srv.web.rpc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class XiotDevRpcClientTest {

    @InjectMocks
    private XiotDevRpcClient xiotDevRpcClient;

    @Test
    void testClassExists() {
        assertNotNull(xiotDevRpcClient);
    }
}