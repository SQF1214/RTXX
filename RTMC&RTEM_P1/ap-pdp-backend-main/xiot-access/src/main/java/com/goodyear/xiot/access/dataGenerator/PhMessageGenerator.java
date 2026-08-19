package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.*;

public class PhMessageGenerator {
    public static List<PropertyPostMessage> createPhMessages(PHData phData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createPhMessage(phData, 1, phData.getWater_ph1()));
        messages.add(createPhMessage(phData, 2, phData.getWater_ph2()));
        List<PropertyPostMessage> propertyPostMessages = DataProcessor.processPhData(messages);
        return propertyPostMessages;
    }

    private static PropertyPostMessage createPhMessage(
            PHData phData, int phNumber, Double value) {

        String equipment = phData.getEquipment().trim();
        char firstChar = equipment.charAt(0);
        char lastChar = equipment.charAt(equipment.length() - 1);
        String deviceNo = String.format("P-E-3-PH-%d", phNumber);

        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceNo);
        properties.put("value", value);

        return MessageBuilder.buildCommonMessage(deviceNo, "PH", properties, phData);
    }
}