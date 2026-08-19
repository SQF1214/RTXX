package com.goodyear.xiot.device.srv.config.kafka;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class KafkaPropertiesConfigTest {

    @InjectMocks
    private KafkaPropertiesConfig kafkaPropertiesConfig;

    @Test
    void testConfigExists() {
        assertNotNull(kafkaPropertiesConfig);
    }
}