package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.*;

public class DataProcessor {
    public static List<PropertyPostMessage> processPressureData(
            List<PropertyPostMessage> messages) {

        for (PropertyPostMessage message : messages) {
            String deviceNo = message.getDeviceNo();
            Map<String, Object> properties = message.getProperties();

            switch (deviceNo) {
                case "P-E-3-TE-Pressure":
                    properties.put("subPartName", "TOP EXTRUDER");
                    properties.put("equipmentPartName", "EXTRLDER");
                    break;
                case "P-E-3-UME-Pressure":
                    properties.put("equipmentPartName", "EXTRLDER");
                    properties.put("subPartName", "UPPER MIDDLE EXTRUDR");
                    break;
                case "P-E-3-LME-Pressure":
                    properties.put("subPartName", "LOWER MIDDLE EXTRUDR");
                    properties.put("equipmentPartName", "EXTRLDER");
                    break;
                case "P-E-3-BE-Pressure":
                    properties.put("subPartName", "BOTTOM EXTRUDER");
                    properties.put("equipmentPartName", "EXTRLDER");
                    break;
                default:
                    continue;
            }

            properties.put("plant", "A7V0");
            properties.put("mu", "MEC");
            properties.put("area", "EXT");
            properties.put("equipmentName", "EXTRL03");
        }

        return messages;
    }

    public static List<PropertyPostMessage> processPhData(
            List<PropertyPostMessage> messages) {

        for (PropertyPostMessage message : messages) {
            Map<String, Object> properties = message.getProperties();
            properties.put("subPartName", "PH WATER SYSTEM NALCO");
            properties.put("plant", "A7VO");
            properties.put("mu", "MEC");
            properties.put("area", "EXT");
            properties.put("equipmentName", "EXTRU03");
            properties.put("equipmentPartName", "COOLLINE");
        }

        return messages;
    }

    public static List<PropertyPostMessage> handleDataMix(List<PropertyPostMessage> sendData) {
        for (PropertyPostMessage sendDatum : sendData) {
            Map<String, Object> properties = sendDatum.getProperties();
            String deviceNo = sendDatum.getDeviceNo();
            switch (deviceNo) {
                case "P-M-4-Electricity-TR401":
                    properties.put("subPartName", "MOTOR");
                    properties.put("equipmentPartName", "MIXINGAR");
                    break;
                case "P-M-4-Electricity-TR402":
                    properties.put("subPartName", "MIXER BODY");
                    properties.put("equipmentPartName", "MIXINGAR");
                    break;
                case "P-M-4-Electricity-TR404":
                    properties.put("subPartName", "ROLL DIE DRIVE MOTOR");
                    properties.put("equipmentPartName", "TSRSHEET");
                    break;
                case "P-M-4-Electricity-TR405":
                    properties.put("subPartName", "TWIN SCREW DRIVE MOTOR");
                    properties.put("equipmentPartName", "TSRSHEET");
                    break;
                default:
                    continue;

            }
            properties.put("plant", "A7VO");
            properties.put("mu", "MEC");
            properties.put("area", "MIX");
            properties.put("equipmentName", "MIXER04");
        }
        return sendData;
    }

    public static List<PropertyPostMessage> processELCMData(List<PropertyPostMessage> messages) {

        return messages;
    }

    public static List<PropertyPostMessage> processCurrentData(List<PropertyPostMessage> messages) {
        for (PropertyPostMessage message : messages) {
            String deviceNo = message.getDeviceNo();
            Map<String, Object> properties = message.getProperties();

            switch (deviceNo) {
                case "P-E-3-TE-Current":
                    properties.put("subPartName", "TOP EXTRUDER");
                    properties.put("equipmentPartName", "EXTRLDER");
                    break;
                case "P-E-3-UME-Current":
                    properties.put("equipmentPartName", "EXTRLDER");
                    properties.put("subPartName", "UPPER MIDDLE EXTRUDR");
                    break;
                case "P-E-3-LME-Current":
                    properties.put("subPartName", "LOWER MIDDLE EXTRUDR");
                    properties.put("equipmentPartName", "EXTRLDER");
                    break;
                case "P-E-3-BE-Current":
                    properties.put("subPartName", "BOTTOM EXTRUDER");
                    properties.put("equipmentPartName", "EXTRLDER");
                    break;
                default:
                    continue;
            }

            properties.put("plant", "A7V0");
            properties.put("mu", "MEC");
            properties.put("area", "EXT");
            properties.put("equipmentName", "EXTRL03");
        }
        return messages;
    }

    public static List<PropertyPostMessage> processCAData(List<PropertyPostMessage> messages) {
        for (PropertyPostMessage sendDatum : messages) {
            Map<String, Object> properties = sendDatum.getProperties();
            String deviceNo = sendDatum.getDeviceNo();
            switch (deviceNo) {
                case "Pul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer":
                    properties.put("subPartName", "");
                    properties.put("equipmentPartName", "");
                    break;
                case "Pul_Mixer4_CA_Pipeline_AB_CL_Totalizer":
                    properties.put("subPartName", "");
                    properties.put("equipmentPartName", "");
                    break;
                case "Pul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate":
                    properties.put("subPartName", "");
                    properties.put("equipmentPartName", "");
                    break;
                case "Pul_Mixer4_CA_Pipeline_AB_CL_Flowrate":
                    properties.put("subPartName", "");
                    properties.put("equipmentPartName", "");
                    break;
                default:
                    continue;

            }
            properties.put("plant", "A7VO");
            properties.put("mu", "MEC");
            properties.put("area", "MIX");
            properties.put("equipmentName", "MIXER04");
        }
        return messages;
    }

    public static List<PropertyPostMessage> processSteamData(List<PropertyPostMessage> messages) {
        for (PropertyPostMessage sendDatum : messages) {
            Map<String, Object> properties = sendDatum.getProperties();
            String deviceNo = sendDatum.getDeviceNo();
            switch (deviceNo) {
                case "Pul_Mixer4_TCU_Steam_AB_CL_Flowrate":
                    properties.put("subPartName", "");
                    properties.put("equipmentPartName", "");
                    break;
                case "Pul_Mixer4_TCU_Steam_AB_CL_Totalizer":
                    properties.put("subPartName", "");
                    properties.put("equipmentPartName", "");
                    break;
                default:
                    properties.put("subPartName", "");
                    properties.put("equipmentPartName", "");
                    continue;

            }
            properties.put("plant", "A7VO");
            properties.put("mu", "MEC");
            properties.put("area", "MIX");
            properties.put("equipmentName", "MIXER04");
        }
        return messages;
    }

    public static List<PropertyPostMessage> processRtmcData(List<PropertyPostMessage> messages) {
        for (PropertyPostMessage message : messages) {
            String deviceNo = message.getDeviceNo();
            Map<String, Object> properties = message.getProperties();

            switch (deviceNo) {
                case "P-E-3-ELE-CAB-E43":
                case "P-E-3-ELE-CAB-E42":
                    properties.put("subPartName", "ELECTRICAL CABINET");
                    properties.put("equipmentPartName", "ELECCABI");
                    break;
                case "P-E-3-Hydraulic":
                    properties.put("subPartName", "HYDRAULIC STATION");
                    properties.put("equipmentPartName", "EXTRUDER");
                    break;
                default:
                    properties.put("subPartName", "");
                    properties.put("equipmentPartName", "");
                    continue;
            }

            properties.put("plant", "A7V0");
            properties.put("mu", "MEC");
            properties.put("area", "EXT");
            properties.put("equipmentName", "EXTRL03");
        }
        return messages;
    }
}