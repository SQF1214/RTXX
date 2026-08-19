package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SteamMessageGeneratorTest {

    private RtemData rtemData;

    @BeforeEach
    void setUp() {
        rtemData = new RtemData();
        // Steam data
        rtemData.setPul_Mixer4_TCU_Steam_AB_CL_Flowrate("50.1");
        rtemData.setPul_Mixer4_TCU_Steam_AB_CL_Totalizer("1000.5");
        
        // Floor humidity data
        rtemData.setPul_Mixer4_Floor1_Humidity_AB_CL_RH("60.1");
        rtemData.setPul_Mixer4_Floor2_Humidity_AB_CL_RH("60.2");
        rtemData.setPul_Mixer4_Floor3_Humidity_AB_CL_RH("60.3");
        
        // Floor temperature data
        rtemData.setPul_Mixer4_Floor1_Temperature_AB_CL_T("25.1");
        rtemData.setPul_Mixer4_Floor2_Temperature_AB_CL_T("25.2");
        rtemData.setPul_Mixer4_Floor3_Temperature_AB_CL_T("25.3");
        
        rtemData.setTimestampUTC("2023-01-01 10:00");
    }

    @Test
    void testCreateAllSteamMessages() {
        // Mock MessageBuilder.buildCommonElectricityMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMessage(anyString(), anyString(), anyMap(), any(RtemData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processSteamData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = SteamMessageGenerator.createAllSteamMessages(rtemData);

            // Verify results
            assertNotNull(result);
            // 2 steam + 3 humidity + 3 temperature = 8 messages
            assertEquals(8, result.size());
        }
    }

    @Test
    void testCreateAllSteamMessagesWithNullValues() {
        // Set some values to null
        rtemData.setPul_Mixer4_TCU_Steam_AB_CL_Flowrate(null);
        rtemData.setPul_Mixer4_Floor1_Humidity_AB_CL_RH(null);

        // Mock MessageBuilder.buildCommonElectricityMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMessage(anyString(), anyString(), anyMap(), any(RtemData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processSteamData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = SteamMessageGenerator.createAllSteamMessages(rtemData);

            // Verify results
            assertNotNull(result);
            assertEquals(8, result.size()); // Should still create 8 messages
        }
    }
}