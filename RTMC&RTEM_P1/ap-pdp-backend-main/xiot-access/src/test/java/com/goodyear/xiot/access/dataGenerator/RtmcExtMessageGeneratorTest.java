package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.ExtRtmcData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RtmcExtMessageGeneratorTest {

    private ExtRtmcData extRtmcData;

    @BeforeEach
    void setUp() {
        extRtmcData = new ExtRtmcData();
        // Voltage data
        extRtmcData.setE42CabinetIncomingVoltageA(220.1f);
        extRtmcData.setE42CabinetIncomingVoltageB(220.2f);
        extRtmcData.setE42CabinetIncomingVoltageC(220.3f);
        extRtmcData.setE43CabinetIncomingVoltageA(230.1f);
        extRtmcData.setE43CabinetIncomingVoltageB(230.2f);
        extRtmcData.setE43CabinetIncomingVoltageC(230.3f);
        
        // Temperature data
        extRtmcData.setHydrualicStationTemperature(45.5f);
        
        // Conveyor speed data
        extRtmcData.setDecline_conveyor_speed(10.1f);
        extRtmcData.setLmac2c_conveyor_speed(10.2f);
        extRtmcData.setDiverter_conveyor_speed(10.3f);
        extRtmcData.setWind_up_approach_conveyor_speed(10.4f);
        extRtmcData.setOverhead_conveyor_speed(10.5f);
        extRtmcData.setCooling_line_conveyor_speed(10.6f);
        
        // Oil pressure data
        extRtmcData.setTop_ext_gearbox_oil_pressure(150.1f);
        extRtmcData.setUpper_mid_ext_gearbox_oil_pressure(150.2f);
        extRtmcData.setLower_mid_ext_gearbox_oil_pressure(150.3f);
        extRtmcData.setBtm_ext_gearbox_oil_pressure(150.4f);
        
        // Oil flowrate data
        extRtmcData.setTop_ext_gearbox_oil_flow(20.1f);
        extRtmcData.setUpper_mid_ext_gearbox_oil_flow(20.2f);
        extRtmcData.setLower_mid_ext_gearbox_oil_flow(20.3f);
        extRtmcData.setBtm_ext_gearbox_oil_flow(20.4f);
        
        extRtmcData.setTimestamp("2023-01-01T10:00:00");
    }

    @Test
    void testCreateAllRtmcMessages() {
        // Mock MessageBuilder.buildCommonRtmcMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonRtmcMessage(anyString(), anyString(), anyMap(), any(ExtRtmcData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processRtmcData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = RtmcExtMessageGenerator.createAllRtmcMessages(extRtmcData);

            // Verify results
            assertNotNull(result);
            // 6 voltage + 1 temperature + 6 conveyor speeds + 8 oil (4 pressure + 4 flowrate) = 21 messages
            assertEquals(21, result.size());
        }
    }

    @Test
    void testCreateAllRtmcMessagesWithNullValues() {
        // Set some values to null (0.0f since they are primitives)
        extRtmcData.setE42CabinetIncomingVoltageA(0.0f);
        extRtmcData.setE43CabinetIncomingVoltageB(0.0f);

        // Mock MessageBuilder.buildCommonRtmcMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonRtmcMessage(anyString(), anyString(), anyMap(), any(ExtRtmcData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.processRtmcData(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Execute the method under test
            List<PropertyPostMessage> result = RtmcExtMessageGenerator.createAllRtmcMessages(extRtmcData);

            // Verify results
            assertNotNull(result);
            assertEquals(21, result.size()); // Should still create 21 messages
        }
    }
}