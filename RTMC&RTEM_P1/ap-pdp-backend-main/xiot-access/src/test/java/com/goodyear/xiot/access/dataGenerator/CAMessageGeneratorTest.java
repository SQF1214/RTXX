package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CAMessageGeneratorTest {

    private RtemData rtemData;

    @BeforeEach
    void setUp() {
        rtemData = new RtemData();
        rtemData.setPul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer("100.0");
        rtemData.setPul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate("50.0");
        rtemData.setPul_Mixer4_CA_Pipeline_AB_CL_Totalizer("200.0");
        rtemData.setPul_Mixer4_CA_Pipeline_AB_CL_Flowrate("75.0");
        rtemData.setTimestampUTC("2023-01-01 10:00");
    }

    @Test
    void testCreateAllCAMessages() {
        // Mock MessageBuilder.buildCommonElectricityMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class)) {
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");
            
            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMessage(anyString(), anyString(), anyMap(), any(RtemData.class)))
                .thenReturn(mockMessage);

            // Execute the method under test
            List<PropertyPostMessage> result = CAMessageGenerator.createAllCAMessages(rtemData);

            // Verify results
            assertNotNull(result);
            assertEquals(4, result.size()); // Should create 4 messages
            
            // Verify DataProcessor.processCAData was called (indirectly by checking result)
            // The actual processing is done in DataProcessor, so we just check the list size
        }
    }

    @Test
    void testCreateAllCAMessagesWithNullValues() {
        // Set some values to null
        rtemData.setPul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer(null);
        rtemData.setPul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate(null);

        // Mock MessageBuilder.buildCommonElectricityMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class)) {
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");
            
            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMessage(anyString(), anyString(), anyMap(), any(RtemData.class)))
                .thenReturn(mockMessage);

            // Execute the method under test
            List<PropertyPostMessage> result = CAMessageGenerator.createAllCAMessages(rtemData);

            // Verify results
            assertNotNull(result);
            assertEquals(4, result.size()); // Should still create 4 messages
        }
    }
}