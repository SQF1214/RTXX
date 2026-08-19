package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LineInProdMessageGeneratorTest {

    private PHData phData;

    @BeforeEach
    void setUp() {
        phData = new PHData();
        phData.setDateTime("20230101100000");
        phData.setLine_in_prod(1L);
        phData.setPcode("PCODE1");
        phData.setProd_speed_takeaway(100.5);
    }

    @Test
    void testCreateMessages() {
        // Mock MessageBuilder.buildLine_in_prodMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class)) {
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildLine_in_prodMessage(anyString(), anyMap(), any(PHData.class)))
                .thenReturn(mockMessage);

            // Execute the method under test
            List<PropertyPostMessage> result = LineInProdMessageGenerator.createMessages(phData);

            // Verify results
            assertNotNull(result);
            assertEquals(1, result.size()); // Should create 1 message
        }
    }

    @Test
    void testCreateMessagesWithNullValues() {
        // Set some values to null
        phData.setLine_in_prod(null);
        phData.setPcode(null);

        // Mock MessageBuilder.buildLine_in_prodMessage to avoid complex setup
        try (MockedStatic<MessageBuilder> mockedMessageBuilder = mockStatic(MessageBuilder.class)) {
            PropertyPostMessage mockMessage = new PropertyPostMessage();
            mockMessage.setDeviceNo("test-device");

            mockedMessageBuilder
                .when(() -> MessageBuilder.buildLine_in_prodMessage(anyString(), anyMap(), any(PHData.class)))
                .thenReturn(mockMessage);

            // Execute the method under test
            List<PropertyPostMessage> result = LineInProdMessageGenerator.createMessages(phData);

            // Verify results
            assertNotNull(result);
            assertEquals(1, result.size()); // Should still create 1 message
        }
    }
}