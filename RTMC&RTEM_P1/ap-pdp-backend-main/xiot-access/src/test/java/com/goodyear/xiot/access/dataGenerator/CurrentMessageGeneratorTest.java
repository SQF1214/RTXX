package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CurrentMessageGeneratorTest {

    private PHData phData;

    @BeforeEach
    void setUp() {
        phData = new PHData();
        phData.setE1Current(10.1);
        phData.setE2Current(10.2);
        phData.setE3Current(10.3);
        phData.setE4Current(10.4);
        phData.setDateTime("2023-01-01_10:00:00");
        phData.setEquipment("EQ001");
    }

    @Test
    void testCreateCurrentMessages() {
        // Mock MessageBuilder.buildCommonMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonMessage(anyString(), anyString(), anyMap(), any(PHData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processCurrentData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = CurrentMessageGenerator.createCurrentMessages(phData);

            // Verify results
            assertNotNull(result);
            assertEquals(4, result.size()); // Should create 4 messages
        }
    }

    @Test
    void testCreateCurrentMessagesWithNullValues() {
        // Set some values to null
        phData.setE1Current(null);
        phData.setE2Current(null);

        // Mock MessageBuilder.buildCommonMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonMessage(anyString(), anyString(), anyMap(), any(PHData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processCurrentData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = CurrentMessageGenerator.createCurrentMessages(phData);

            // Verify results
            assertNotNull(result);
            assertEquals(4, result.size()); // Should still create 4 messages
        }
    }
}