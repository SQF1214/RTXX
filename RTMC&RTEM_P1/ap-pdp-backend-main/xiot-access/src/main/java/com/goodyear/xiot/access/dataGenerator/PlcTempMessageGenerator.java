package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PlcData;
import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlcTempMessageGenerator {
    public static List<PropertyPostMessage> createAllSteamMessages(PlcData plcData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createPlcMessage(plcData, "P-M-4-Temp-Laydown-Temp", plcData.getStockTempLaydown()));
        messages.add(createPlcMessage(plcData, "P-M-4-Temp-Takeaway-Temp", plcData.getStockTempTakeaway()));
        List<PropertyPostMessage> propertyPostMessages = DataProcessor.processSteamData(messages);
        return propertyPostMessages;
    }

    private static PropertyPostMessage createPlcMessage(PlcData plcData, String deviceType, Double fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        properties.put("value", fieldPrefix);
        return MessageBuilder.buildPlcMessage(deviceType, "RTEM-Temperature", properties, plcData);
    }
}
