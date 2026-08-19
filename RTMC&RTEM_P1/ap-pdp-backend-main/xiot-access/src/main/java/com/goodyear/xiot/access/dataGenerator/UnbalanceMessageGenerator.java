package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UnbalanceMessageGenerator {

    public static List<PropertyPostMessage> createAllUnbalanceMessages(RtemData rtemData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createUnbalanceMessage(rtemData, "TR404-Current", rtemData.getPul_TR404_AB_PM1000_Current_unbalance()));
        messages.add(createUnbalanceMessage(rtemData, "TR404-Voltage", rtemData.getPul_TR404_AB_PM1000_Voltage_unbalance()));
        messages.add(createUnbalanceMessage(rtemData, "TR405-Current", rtemData.getPul_TR405_AB_PM1000_Current_unbalance()));
        messages.add(createUnbalanceMessage(rtemData, "TR405-Voltage", rtemData.getPul_TR405_AB_PM1000_Voltage_unbalance()));

        messages.add(createUnbalanceMessage(rtemData, "TR402-Current", rtemData.getPul_TR402_AB_PM3000_Current_unbalance()));
        messages.add(createUnbalanceMessage(rtemData, "TR402-Voltage", rtemData.getPul_TR402_AB_PM3000_Voltage_unbalance()));
        messages.add(createUnbalanceMessage(rtemData, "TR401-Current", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Current_unbalance()));
        messages.add(createUnbalanceMessage(rtemData, "TR401-Voltage", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Voltage_unbalance()));
       // List<PropertyPostMessage> propertyPostMessages = DataProcessor.processCAData(messages);
        return messages;
    }

    private static PropertyPostMessage createUnbalanceMessage(
            RtemData rtemData, String deviceType, String fieldPrefix) {

        String deviceNo = String.format("P-M-4-Electricity-%s-Unbalance", deviceType);

        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceNo);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonElectricityMessage(deviceNo, "Unbalance", properties, rtemData);

    }
}