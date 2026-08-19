package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PlcData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlcTempMessageGeneratorTest {

    private PlcData plcData;

    @BeforeEach
    void setUp() {
        plcData = new PlcData();
        plcData.setStockTempLaydown(80.5);
        plcData.setStockTempTakeaway(85.0);
        plcData.setTimestamp(1672531200000L); // 2023-01-01 00:00:00 UTC
    }

    @Test
    void testCreateAllSteamMessages() {
        // Mock MessageBuilder.buildPlcMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildPlcMessage(anyString(), anyString(), anyMap(), any(PlcData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processSteamData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = PlcTempMessageGenerator.createAllSteamMessages(plcData);

            // Verify results
            assertNotNull(result);
            assertEquals(2, result.size()); // Should create 2 messages
        }
    }

    @Test
    void testCreateAllSteamMessagesWithNullValues() {
        // Set some values to null
        plcData.setStockTempLaydown(null);
        plcData.setStockTempTakeaway(null);

        // Mock MessageBuilder.buildPlcMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildPlcMessage(anyString(), anyString(), anyMap(), any(PlcData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processSteamData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = PlcTempMessageGenerator.createAllSteamMessages(plcData);

            // Verify results
            assertNotNull(result);
            assertEquals(2, result.size()); // Should still create 2 messages
        }
    }
}