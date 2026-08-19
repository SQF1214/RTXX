package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.*;

public class PressureMessageGenerator {
    public static List<PropertyPostMessage> createPressureMessages(PHData phData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createPressureMessage(phData, "TE", phData.getE1HeadPres()));
        messages.add(createPressureMessage(phData, "UME", phData.getE2HeadPres()));
        messages.add(createPressureMessage(phData, "LME", phData.getE3HeadPres()));
        messages.add(createPressureMessage(phData, "BE", phData.getE4HeadPres()));
        List<PropertyPostMessage> propertyPostMessages = DataProcessor.processPressureData(messages);
        return propertyPostMessages;
    }

    private static PropertyPostMessage createPressureMessage(
            PHData phData, String pressureType, Double value) {

        String deviceNo = String.format("P-E-3-%s-Pressure", pressureType);
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceNo);
        properties.put("value", value);

        return MessageBuilder.buildCommonMessage(deviceNo, "PRESSURE", properties, phData);
    }
}