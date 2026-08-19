package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExtSpeedMessageGenerator {
    public static List<PropertyPostMessage> createCurrentMessages(PHData phData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createExtSpeedMessage(phData, "P-E-3-ConveyorSpeed-Overhead-PLC", phData.getWindupoh()));
        messages.add(createExtSpeedMessage(phData, "P-E-3-ConveyorSpeed-Diverter-PLC", phData.getBlowoff2()));
        messages.add(createExtSpeedMessage(phData, "P-E-3-ConveyorSpeed-LMAC2-PLC", phData.getCutting()));
        messages.add(createExtSpeedMessage(phData, "P-E-3-ConveyorSpeed-Approch-PLC", phData.getWindupapproach()));
        messages.add(createExtSpeedMessage(phData, "P-E-3-ConveyorSpeed-Decline-PLC", phData.getDecline()));
        messages.add(createExtSpeedMessage(phData, "P-E-3-ConveyorSpeed-Cooling-PLC", phData.getCooling2()));
        return messages;
    }

    private static PropertyPostMessage createExtSpeedMessage(
            PHData phData, String pressureType, Double value) {

        String deviceNo = pressureType;
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceNo);
        properties.put("value", value);

        return MessageBuilder.buildCommonSpeedExtMessage(deviceNo, "Speed", properties, phData);
    }
}