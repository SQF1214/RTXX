package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExtSpeedMessageGeneratorTest {

    private PHData phData;

    @BeforeEach
    void setUp() {
        phData = new PHData();
        phData.setWindupoh(10.1);
        phData.setBlowoff2(20.2);
        phData.setCutting(30.3);
        phData.setWindupapproach(40.4);
        phData.setDecline(50.5);
        phData.setCooling2(60.6);
        phData.setDateTime("2023-01-01_10:00:00");
    }

    @Test
    void testCreateCurrentMessages() {
        // Mock MessageBuilder.buildCommonSpeedExtMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class)) {
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonSpeedExtMessage(anyString(), anyString(), anyMap(), any(PHData.class)))
                .thenReturn(mockMessage);

            // Execute the method under test
            List<PropertyPostMessage> result = ExtSpeedMessageGenerator.createCurrentMessages(phData);

            // Verify results
            assertNotNull(result);
            assertEquals(6, result.size()); // Should create 6 messages
        }
    }

    @Test
    void testCreateCurrentMessagesWithNullValues() {
        // Set some values to null
        phData.setWindupoh(null);
        phData.setBlowoff2(null);

        // Mock MessageBuilder.buildCommonSpeedExtMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class)) {
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonSpeedExtMessage(anyString(), anyString(), anyMap(), any(PHData.class)))
                .thenReturn(mockMessage);

            // Execute the method under test
            List<PropertyPostMessage> result = ExtSpeedMessageGenerator.createCurrentMessages(phData);

            // Verify results
            assertNotNull(result);
            assertEquals(6, result.size()); // Should still create 6 messages
        }
    }
}