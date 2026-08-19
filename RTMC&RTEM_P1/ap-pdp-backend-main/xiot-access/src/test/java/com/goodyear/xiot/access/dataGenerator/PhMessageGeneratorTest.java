package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PhMessageGeneratorTest {

    private PHData phData;

    @BeforeEach
    void setUp() {
        phData = new PHData();
        phData.setWater_ph1(7.5);
        phData.setWater_ph2(8.0);
        phData.setDateTime("2023-01-01_10:00:00");
        phData.setEquipment("EQ001");
    }

    @Test
    void testCreatePhMessages() {
        // Mock MessageBuilder.buildCommonMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonMessage(anyString(), anyString(), anyMap(), any(PHData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processPhData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = PhMessageGenerator.createPhMessages(phData);

            // Verify results
            assertNotNull(result);
            assertEquals(2, result.size()); // Should create 2 messages
        }
    }

    @Test
    void testCreatePhMessagesWithNullValues() {
        // Set some values to null
        phData.setWater_ph1(null);
        phData.setWater_ph2(null);

        // Mock MessageBuilder.buildCommonMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonMessage(anyString(), anyString(), anyMap(), any(PHData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processPhData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = PhMessageGenerator.createPhMessages(phData);

            // Verify results
            assertNotNull(result);
            assertEquals(2, result.size()); // Should still create 2 messages
        }
    }
}