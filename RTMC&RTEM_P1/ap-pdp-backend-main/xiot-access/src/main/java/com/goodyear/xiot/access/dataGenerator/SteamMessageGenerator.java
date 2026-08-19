package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SteamMessageGenerator {
    public static List<PropertyPostMessage> createAllSteamMessages(RtemData rtemData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createSteamMessage(rtemData, "P-M-4-STEAM-TCU", rtemData.getPul_Mixer4_TCU_Steam_AB_CL_Flowrate()));
        messages.add(createSteamMessage(rtemData, "P-M-4-STEAM-TCUTotal", rtemData.getPul_Mixer4_TCU_Steam_AB_CL_Totalizer()));

        messages.add(createFloorHumidityMessage(rtemData, "P-M-4-Temp-FL1-Humidity", rtemData.getPul_Mixer4_Floor1_Humidity_AB_CL_RH()));
        messages.add(createFloorHumidityMessage(rtemData, "P-M-4-Temp-FL2-Humidity", rtemData.getPul_Mixer4_Floor2_Humidity_AB_CL_RH()));
        messages.add(createFloorHumidityMessage(rtemData, "P-M-4-Temp-FL3-Humidity", rtemData.getPul_Mixer4_Floor3_Humidity_AB_CL_RH()));
        messages.add(createFloorTemperatureMessage(rtemData, "P-M-4-Temp-FL1-Temp", rtemData.getPul_Mixer4_Floor1_Temperature_AB_CL_T()));
        messages.add(createFloorTemperatureMessage(rtemData, "P-M-4-Temp-FL2-Temp", rtemData.getPul_Mixer4_Floor2_Temperature_AB_CL_T()));
        messages.add(createFloorTemperatureMessage(rtemData, "P-M-4-Temp-FL3-Temp", rtemData.getPul_Mixer4_Floor3_Temperature_AB_CL_T()));
        List<PropertyPostMessage> propertyPostMessages = DataProcessor.processSteamData(messages);
        return propertyPostMessages;
    }

    private static PropertyPostMessage createSteamMessage(
            RtemData rtemData, String deviceType, String fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonElectricityMessage(deviceType, "STEAM", properties, rtemData);

    }

    private static PropertyPostMessage createFloorTemperatureMessage(
            RtemData rtemData, String deviceType, String fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonElectricityMessage(deviceType, "RTEM-Temperature", properties, rtemData);

    }
    private static PropertyPostMessage createFloorHumidityMessage(
            RtemData rtemData, String deviceType, String fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonElectricityMessage(deviceType, "RTEM-Humidity", properties, rtemData);

    }
}
