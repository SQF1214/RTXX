package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CurrentMessageGenerator {
    public static List<PropertyPostMessage> createCurrentMessages(PHData phData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createCurrentMessage(phData, "TE", phData.getE1Current()));
        messages.add(createCurrentMessage(phData, "UME", phData.getE2Current()));
        messages.add(createCurrentMessage(phData, "LME", phData.getE3Current()));
        messages.add(createCurrentMessage(phData, "BE", phData.getE4Current()));
        List<PropertyPostMessage> propertyPostMessages = DataProcessor.processCurrentData(messages);
        return propertyPostMessages;
    }

    private static PropertyPostMessage createCurrentMessage(
            PHData phData, String pressureType, Double value) {

        String deviceNo = String.format("P-E-3-%s-Current", pressureType);
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceNo);
        properties.put("value", value);

        return MessageBuilder.buildCommonMessage(deviceNo, "CURRENT", properties, phData);
    }
}