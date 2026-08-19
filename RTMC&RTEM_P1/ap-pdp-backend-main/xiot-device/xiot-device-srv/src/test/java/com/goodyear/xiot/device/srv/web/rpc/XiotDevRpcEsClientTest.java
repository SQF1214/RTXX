package com.goodyear.xiot.device.srv.web.rpc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class XiotDevRpcEsClientTest {

    @InjectMocks
    private XiotDevRpcEsClient xiotDevRpcEsClient;

    @Test
    void testClassExists() {
        assertNotNull(xiotDevRpcEsClient);
    }
}