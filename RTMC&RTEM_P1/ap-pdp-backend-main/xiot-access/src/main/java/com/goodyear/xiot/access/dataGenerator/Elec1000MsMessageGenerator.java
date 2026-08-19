package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.ElcMsData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Elec1000MsMessageGenerator {
    private static final String DEVICE_PREFIX = "P-M-4-Electricity-TR402-Energy-Consumption";

    public static List<PropertyPostMessage> createMessages(ElcMsData elcMsData) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        messages.add(createMessage(elcMsData));
        List<PropertyPostMessage> propertyPostMessages = DataProcessor.processELCMData(messages);
        return propertyPostMessages;
    }

    private static PropertyPostMessage createMessage(ElcMsData elcMsData) {
        String deviceNo = DEVICE_PREFIX;
        Map<String, Object> properties = new HashMap<>();
        properties.put("mixerPower", elcMsData.getMixerPower());
        properties.put("batchEnergy", elcMsData.getBatchEnergy());
        properties.put("dischargeTime", elcMsData.getDischargeTime());
        properties.put("chargeTime", elcMsData.getChargeTime());
        properties.put("compoundName", elcMsData.getCompoundName());
        properties.put("batchNum", elcMsData.getBatchNum());
        properties.put("runNum", elcMsData.getRunNum());
        properties.put("compoundRev ", elcMsData.getCompoundRev());
        return MessageBuilder.buildCommonElectricityMSMessage(deviceNo, "Electricity_ms", properties, elcMsData);
    }
}
