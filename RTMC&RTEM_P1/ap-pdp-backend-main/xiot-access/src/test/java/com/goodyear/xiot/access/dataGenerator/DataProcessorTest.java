package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.kafka.PropertyPostMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DataProcessorTest {

    private List<PropertyPostMessage> messages;

    @BeforeEach
    void setUp() {
        messages = new ArrayList<>();
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo("test-device");
        Map<String, Object> properties = new HashMap<>();
        properties.put("key", "value");
        message.setProperties(properties);
        messages.add(message);
    }

    @Test
    void testProcessPressureData() {
        // Test with a known device number
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo("P-E-3-TE-Pressure");
        Map<String, Object> properties = new HashMap<>();
        message.setProperties(properties);
        List<PropertyPostMessage> testMessages = new ArrayList<>();
        testMessages.add(message);

        List<PropertyPostMessage> result = DataProcessor.processPressureData(testMessages);

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals("TOP EXTRUDER", result.get(0).getProperties().get("subPartName"));
        assertEquals("EXTRLDER", result.get(0).getProperties().get("equipmentPartName"));
        assertEquals("A7V0", result.get(0).getProperties().get("plant"));
        assertEquals("MEC", result.get(0).getProperties().get("mu"));
        assertEquals("EXT", result.get(0).getProperties().get("area"));
        assertEquals("EXTRL03", result.get(0).getProperties().get("equipmentName"));
    }

    @Test
    void testProcessPhData() {
        List<PropertyPostMessage> result = DataProcessor.processPhData(messages);

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals("PH WATER SYSTEM NALCO", result.get(0).getProperties().get("subPartName"));
        assertEquals("A7VO", result.get(0).getProperties().get("plant"));
        assertEquals("MEC", result.get(0).getProperties().get("mu"));
        assertEquals("EXT", result.get(0).getProperties().get("area"));
        assertEquals("EXTRU03", result.get(0).getProperties().get("equipmentName"));
        assertEquals("COOLLINE", result.get(0).getProperties().get("equipmentPartName"));
    }

    @Test
    void testHandleDataMix() {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo("P-M-4-Electricity-TR401");
        Map<String, Object> properties = new HashMap<>();
        message.setProperties(properties);
        List<PropertyPostMessage> testMessages = new ArrayList<>();
        testMessages.add(message);

        List<PropertyPostMessage> result = DataProcessor.handleDataMix(testMessages);

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals("MOTOR", result.get(0).getProperties().get("subPartName"));
        assertEquals("MIXINGAR", result.get(0).getProperties().get("equipmentPartName"));
        assertEquals("A7VO", result.get(0).getProperties().get("plant"));
        assertEquals("MEC", result.get(0).getProperties().get("mu"));
        assertEquals("MIX", result.get(0).getProperties().get("area"));
        assertEquals("MIXER04", result.get(0).getProperties().get("equipmentName"));
    }

    @Test
    void testProcessELCMData() {
        List<PropertyPostMessage> result = DataProcessor.processELCMData(messages);

        assertNotNull(result);
        assertEquals(messages, result); // Should return the same list
    }

    @Test
    void testProcessCurrentData() {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo("P-E-3-TE-Current");
        Map<String, Object> properties = new HashMap<>();
        message.setProperties(properties);
        List<PropertyPostMessage> testMessages = new ArrayList<>();
        testMessages.add(message);

        List<PropertyPostMessage> result = DataProcessor.processCurrentData(testMessages);

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals("TOP EXTRUDER", result.get(0).getProperties().get("subPartName"));
        assertEquals("EXTRLDER", result.get(0).getProperties().get("equipmentPartName"));
        assertEquals("A7V0", result.get(0).getProperties().get("plant"));
        assertEquals("MEC", result.get(0).getProperties().get("mu"));
        assertEquals("EXT", result.get(0).getProperties().get("area"));
        assertEquals("EXTRL03", result.get(0).getProperties().get("equipmentName"));
    }

    @Test
    void testProcessCAData() {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo("Pul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer");
        Map<String, Object> properties = new HashMap<>();
        message.setProperties(properties);
        List<PropertyPostMessage> testMessages = new ArrayList<>();
        testMessages.add(message);

        List<PropertyPostMessage> result = DataProcessor.processCAData(testMessages);

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals("", result.get(0).getProperties().get("subPartName"));
        assertEquals("", result.get(0).getProperties().get("equipmentPartName"));
        assertEquals("A7VO", result.get(0).getProperties().get("plant"));
        assertEquals("MEC", result.get(0).getProperties().get("mu"));
        assertEquals("MIX", result.get(0).getProperties().get("area"));
        assertEquals("MIXER04", result.get(0).getProperties().get("equipmentName"));
    }

    @Test
    void testProcessSteamData() {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo("Pul_Mixer4_TCU_Steam_AB_CL_Flowrate");
        Map<String, Object> properties = new HashMap<>();
        message.setProperties(properties);
        List<PropertyPostMessage> testMessages = new ArrayList<>();
        testMessages.add(message);

        List<PropertyPostMessage> result = DataProcessor.processSteamData(testMessages);

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals("", result.get(0).getProperties().get("subPartName"));
        assertEquals("", result.get(0).getProperties().get("equipmentPartName"));
        assertEquals("A7VO", result.get(0).getProperties().get("plant"));
        assertEquals("MEC", result.get(0).getProperties().get("mu"));
        assertEquals("MIX", result.get(0).getProperties().get("area"));
        assertEquals("MIXER04", result.get(0).getProperties().get("equipmentName"));
    }

    @Test
    void testProcessRtmcData() {
        PropertyPostMessage message = new PropertyPostMessage();
        message.setDeviceNo("P-E-3-ELE-CAB-E43");
        Map<String, Object> properties = new HashMap<>();
        message.setProperties(properties);
        List<PropertyPostMessage> testMessages = new ArrayList<>();
        testMessages.add(message);

        List<PropertyPostMessage> result = DataProcessor.processRtmcData(testMessages);

        assertNotNull(result);
        assertFalse(result.isEmpty());
        // Check that properties were set (actual values would depend on implementation)
        assertNotNull(result.get(0).getProperties().get("plant"));
        assertNotNull(result.get(0).getProperties().get("mu"));
        assertNotNull(result.get(0).getProperties().get("area"));
        assertNotNull(result.get(0).getProperties().get("equipmentName"));
    }
}