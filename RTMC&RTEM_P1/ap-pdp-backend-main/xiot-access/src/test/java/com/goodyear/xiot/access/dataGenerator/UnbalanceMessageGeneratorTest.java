package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UnbalanceMessageGeneratorTest {

    private RtemData rtemData;

    @BeforeEach
    void setUp() {
        rtemData = new RtemData();
        // TR404 data
        rtemData.setPul_TR404_AB_PM1000_Current_unbalance("1.1");
        rtemData.setPul_TR404_AB_PM1000_Voltage_unbalance("2.1");
        
        // TR405 data
        rtemData.setPul_TR405_AB_PM1000_Current_unbalance("1.2");
        rtemData.setPul_TR405_AB_PM1000_Voltage_unbalance("2.2");
        
        // TR402 data
        rtemData.setPul_TR402_AB_PM3000_Current_unbalance("1.3");
        rtemData.setPul_TR402_AB_PM3000_Voltage_unbalance("2.3");
        
        // TR401 data
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Current_unbalance("1.4");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Voltage_unbalance("2.4");
        
        rtemData.setTimestampUTC("2023-01-01 10:00");
    }

    @Test
    void testCreateAllUnbalanceMessages() {
        // Mock MessageBuilder.buildCommonElectricityMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class)) {
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMessage(anyString(), anyString(), anyMap(), any(RtemData.class)))
                .thenReturn(mockMessage);

            // Execute the method under test
            List<PropertyPostMessage> result = UnbalanceMessageGenerator.createAllUnbalanceMessages(rtemData);

            // Verify results
            assertNotNull(result);
            // 8 messages (4 devices * 2 types)
            assertEquals(8, result.size());
        }
    }

    @Test
    void testCreateAllUnbalanceMessagesWithNullValues() {
        // Set some values to null
        rtemData.setPul_TR404_AB_PM1000_Current_unbalance(null);
        rtemData.setPul_TR405_AB_PM1000_Voltage_unbalance(null);

        // Mock MessageBuilder.buildCommonElectricityMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class)) {
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMessage(anyString(), anyString(), anyMap(), any(RtemData.class)))
                .thenReturn(mockMessage);

            // Execute the method under test
            List<PropertyPostMessage> result = UnbalanceMessageGenerator.createAllUnbalanceMessages(rtemData);

            // Verify results
            assertNotNull(result);
            assertEquals(8, result.size()); // Should still create 8 messages
        }
    }
}