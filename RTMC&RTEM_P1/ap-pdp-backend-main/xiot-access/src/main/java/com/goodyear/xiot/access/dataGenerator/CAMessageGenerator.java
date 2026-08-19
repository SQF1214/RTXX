package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.*;

public class CAMessageGenerator {
    private static final String DEVICE_PREFIX = "P-M-4-CA-";

    public static List<PropertyPostMessage> createAllCAMessages(RtemData rtemData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createCAMessage(rtemData, "RAM", rtemData.getPul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer()));
        messages.add(createCAMessage(rtemData, "RAM-Flowrate", rtemData.getPul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate()));
        messages.add(createCAMessage(rtemData, "Other", rtemData.getPul_Mixer4_CA_Pipeline_AB_CL_Totalizer()));
        messages.add(createCAMessage(rtemData, "Other-Flowrate", rtemData.getPul_Mixer4_CA_Pipeline_AB_CL_Flowrate()));
        List<PropertyPostMessage> propertyPostMessages = DataProcessor.processCAData(messages);
        return propertyPostMessages;
    }

    private static PropertyPostMessage createCAMessage(
            RtemData rtemData, String deviceType, String fieldPrefix) {

        String deviceNo = String.format("P-M-4-CA-%s", deviceType);

        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceNo);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonElectricityMessage(deviceNo, "CA", properties, rtemData);

    }
}