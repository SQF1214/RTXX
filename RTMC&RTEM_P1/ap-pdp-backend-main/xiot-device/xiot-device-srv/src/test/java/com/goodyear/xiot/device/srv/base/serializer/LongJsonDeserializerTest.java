package com.goodyear.xiot.device.srv.base.serializer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class LongJsonDeserializerTest {

    @InjectMocks
    private LongJsonDeserializer longJsonDeserializer;

    @Test
    void testDeserializerExists() {
        assertNotNull(longJsonDeserializer);
    }
}