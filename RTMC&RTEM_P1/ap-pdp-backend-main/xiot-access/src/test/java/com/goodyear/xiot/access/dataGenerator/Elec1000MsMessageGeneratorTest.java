package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.ElcMsData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Elec1000MsMessageGeneratorTest {

    private ElcMsData elcMsData;

    @BeforeEach
    void setUp() {
        elcMsData = new ElcMsData();
        elcMsData.setBatchNum(1);
        elcMsData.setChargeTime(100.0);
        elcMsData.setDischargeTime(200.0);
        elcMsData.setMixerPower(50);
        elcMsData.setCompoundName("CompoundA");
        elcMsData.setCompoundRev(1);
        elcMsData.setTimestamp(1672531200000L); // 2023-01-01 00:00:00 UTC
    }

    @Test
    void testCreateMessages() {
        // Mock MessageBuilder.buildCommonElectricityMSMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMSMessage(anyString(), anyString(), anyMap(), any(ElcMsData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processELCMData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = Elec1000MsMessageGenerator.createMessages(elcMsData);

            // Verify results
            assertNotNull(result);
            assertEquals(1, result.size()); // Should create 1 message
        }
    }

    @Test
    void testCreateMessagesWithNullValues() {
        // Set some values to null
        elcMsData.setChargeTime(null);
        elcMsData.setMixerPower(null);

        // Mock MessageBuilder.buildCommonElectricityMSMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMSMessage(anyString(), anyString(), anyMap(), any(ElcMsData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processELCMData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = Elec1000MsMessageGenerator.createMessages(elcMsData);

            // Verify results
            assertNotNull(result);
            assertEquals(1, result.size()); // Should still create 1 message
        }
    }
}