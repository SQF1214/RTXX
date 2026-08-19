package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ElectricityMessageGeneratorTest {

    private RtemData rtemData;

    @BeforeEach
    void setUp() {
        rtemData = new RtemData();
        // TR401 data
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1("220.1");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V2("220.2");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V3("220.3");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I1("10.1");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I2("10.2");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I3("10.3");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_kWh("1000.5");
        
        // TR402 data
        rtemData.setPul_TR402_AB_PM3000_kWh_E0("100");
        rtemData.setPul_TR402_AB_PM3000_kWh_E3("200");
        rtemData.setPul_TR402_AB_PM3000_kWh_E6("300");
        rtemData.setPul_TR402_AB_PM3000_V1("230.1");
        rtemData.setPul_TR402_AB_PM3000_V2("230.2");
        rtemData.setPul_TR402_AB_PM3000_V3("230.3");
        rtemData.setPul_TR402_AB_PM3000_I1("15.1");
        rtemData.setPul_TR402_AB_PM3000_I2("15.2");
        rtemData.setPul_TR402_AB_PM3000_I3("15.3");
        
        // TR404 data
        rtemData.setPul_TR404_AB_PM1000_V1("240.1");
        rtemData.setPul_TR404_AB_PM1000_V2("240.2");
        rtemData.setPul_TR404_AB_PM1000_V3("240.3");
        rtemData.setPul_TR404_AB_PM1000_I1("20.1");
        rtemData.setPul_TR404_AB_PM1000_I2("20.2");
        rtemData.setPul_TR404_AB_PM1000_I3("20.3");
        rtemData.setPul_TR404_AB_PM1000_kWh("2000.5");
        
        // TR405 data
        rtemData.setPul_TR405_AB_PM1000_kWh("3000.5");
        rtemData.setPul_TR405_AB_PM1000_V1("250.1");
        rtemData.setPul_TR405_AB_PM1000_V2("250.2");
        rtemData.setPul_TR405_AB_PM1000_V3("250.3");
        rtemData.setPul_TR405_AB_PM1000_I1("25.1");
        rtemData.setPul_TR405_AB_PM1000_I2("25.2");
        rtemData.setPul_TR405_AB_PM1000_I3("25.3");
        
        rtemData.setTimestampUTC("2023-01-01 10:00");
    }

    @Test
    void testCreateAllElectricityMessages() {
        // Mock MessageBuilder.buildCommonElectricityMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMessage(anyString(), anyString(), anyMap(), any(RtemData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.handleDataMix(anyList()))
                .thenCallRealMethod();

            // Execute the method under test
            List<PropertyPostMessage> result = ElectricityMessageGenerator.createAllElectricityMessages(rtemData);

            // Verify results
            assertNotNull(result);
            // TR401: 7 messages (V1,V2,V3,I1,I2,I3,kWh)
            // TR402: 7 messages (KWH,V1,V2,V3,I1,I2,I3)
            // TR404: 7 messages (V1,V2,V3,I1,I2,I3,kWh)
            // TR405: 7 messages (V1,V2,V3,I1,I2,I3,kWh)
            assertEquals(28, result.size());
        }
    }

    @Test
    void testParseNumber() {
        // Test integer parsing
        assertEquals(123, ElectricityMessageGenerator.parseNumber("123"));
        
        // Test double parsing
        assertEquals(123.45, ElectricityMessageGenerator.parseNumber("123.45"));
        
        // Test invalid number
        assertNull(ElectricityMessageGenerator.parseNumber("invalid"));
        
        // Test null
        assertNull(ElectricityMessageGenerator.parseNumber(null));
    }

    @Test
    void testCreateAllElectricityMessagesWithNullValues() {
        // Set some values to null
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1(null);
        rtemData.setPul_TR402_AB_PM3000_kWh_E0(null);

        // Mock MessageBuilder.buildCommonElectricityMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class);
             MockedStatic<DataProcessor> mockedDataProcessor = mockStatic(DataProcessor.class)) {
            
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildCommonElectricityMessage(anyString(), anyString(), anyMap(), any(RtemData.class)))
                .thenReturn(mockMessage);
                
            mockedDataProcessor
                .when(() -> DataProcessor.handleDataMix(anyList()))
                .thenCallRealMethod();

            // Execute the method under test
            List<PropertyPostMessage> result = ElectricityMessageGenerator.createAllElectricityMessages(rtemData);

            // Verify results
            assertNotNull(result);
            assertEquals(28, result.size()); // Should still create 28 messages
        }
    }
}