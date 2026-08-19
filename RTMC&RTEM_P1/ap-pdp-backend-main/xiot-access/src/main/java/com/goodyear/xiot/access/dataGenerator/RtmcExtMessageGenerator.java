package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.ExtRtmcData;
import com.goodyear.xiot.access.dto.RtemData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RtmcExtMessageGenerator {
    public static List<PropertyPostMessage> createAllRtmcMessages(ExtRtmcData extRtmcData) {
        List<PropertyPostMessage> messages = new ArrayList<>();

        messages.add(createRtmcMessage(extRtmcData, "P-E-3-ELE-CAB-E42-VA", extRtmcData.getE42CabinetIncomingVoltageA()));
        messages.add(createRtmcMessage(extRtmcData, "P-E-3-ELE-CAB-E42-VB", extRtmcData.getE42CabinetIncomingVoltageB()));
        messages.add(createRtmcMessage(extRtmcData, "P-E-3-ELE-CAB-E42-VC", extRtmcData.getE42CabinetIncomingVoltageC()));
        messages.add(createRtmcMessage(extRtmcData, "P-E-3-ELE-CAB-E43-VA", extRtmcData.getE43CabinetIncomingVoltageA()));
        messages.add(createRtmcMessage(extRtmcData, "P-E-3-ELE-CAB-E43-VB", extRtmcData.getE43CabinetIncomingVoltageB()));
        messages.add(createRtmcMessage(extRtmcData, "P-E-3-ELE-CAB-E43-VC", extRtmcData.getE43CabinetIncomingVoltageC()));
        messages.add(createRtmcMessageT(extRtmcData, "P-E-3-Hydraulic-Temp", extRtmcData.getHydrualicStationTemperature()));

        messages.add(createRtmcMessageConveyor(extRtmcData, "P-E-3-ConveyorSpeed-Decline-Sensor", extRtmcData.getDecline_conveyor_speed()));
        messages.add(createRtmcMessageConveyor(extRtmcData, "P-E-3-ConveyorSpeed-LMAC2-Sensor", extRtmcData.getLmac2c_conveyor_speed()));
        messages.add(createRtmcMessageConveyor(extRtmcData, "P-E-3-ConveyorSpeed-Diverter-Sensor", extRtmcData.getDiverter_conveyor_speed()));
        messages.add(createRtmcMessageConveyor(extRtmcData, "P-E-3-ConveyorSpeed-Approch-Sensor", extRtmcData.getWind_up_approach_conveyor_speed()));
        messages.add(createRtmcMessageConveyor(extRtmcData, "P-E-3-ConveyorSpeed-Overhead-Sensor", extRtmcData.getOverhead_conveyor_speed()));
        messages.add(createRtmcMessageConveyor(extRtmcData, "P-E-3-ConveyorSpeed-Cooling-Sensor", extRtmcData.getCooling_line_conveyor_speed()));


        messages.add(createRtmcMessageOil(extRtmcData, "P-E-3-TE-Oil-Pressure", extRtmcData.getTop_ext_gearbox_oil_pressure()));
        messages.add(createRtmcMessageOil(extRtmcData, "P-E-3-UME-Oil-Pressure", extRtmcData.getUpper_mid_ext_gearbox_oil_pressure()));
        messages.add(createRtmcMessageOil(extRtmcData, "P-E-3-LME-Oil-Pressure", extRtmcData.getLower_mid_ext_gearbox_oil_pressure()));
        messages.add(createRtmcMessageOil(extRtmcData, "P-E-3-BE-Oil-Pressure", extRtmcData.getBtm_ext_gearbox_oil_pressure()));

        messages.add(createRtmcMessageOilFlowrate(extRtmcData, "P-E-3-TE-Oil-Flowrate", extRtmcData.getTop_ext_gearbox_oil_flow()));
        messages.add(createRtmcMessageOilFlowrate(extRtmcData, "P-E-3-UME-Oil-Flowrate", extRtmcData.getUpper_mid_ext_gearbox_oil_flow()));
        messages.add(createRtmcMessageOilFlowrate(extRtmcData, "P-E-3-LME-Oil-Flowrate", extRtmcData.getLower_mid_ext_gearbox_oil_flow()));
        messages.add(createRtmcMessageOilFlowrate(extRtmcData, "P-E-3-BE-Oil-Flowrate", extRtmcData.getBtm_ext_gearbox_oil_flow()));


        List<PropertyPostMessage> propertyPostMessages = DataProcessor.processRtmcData(messages);
        return propertyPostMessages;
    }

    private static PropertyPostMessage createRtmcMessage(
            ExtRtmcData rtemData, String deviceType, float fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonRtmcMessage("P-E-3-ELE-CAB", "RTMC-Voltage", properties, rtemData);

    }
    private static PropertyPostMessage createRtmcMessageT(
            ExtRtmcData rtemData, String deviceType, float fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonRtmcMessage("P-E-3-Hydraulic", "Temperature", properties, rtemData);

    }
    private static PropertyPostMessage createRtmcMessageConveyor(
            ExtRtmcData rtemData, String deviceType, float fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonRtmcMessage("P-E-3-Speed", "Speed", properties, rtemData);

    }
    private static PropertyPostMessage createRtmcMessageOil(
            ExtRtmcData rtemData, String deviceType, float fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonRtmcMessage("P-E-3-Oil", "Oil", properties, rtemData);

    }
    private static PropertyPostMessage createRtmcMessageOilFlowrate(
            ExtRtmcData rtemData, String deviceType, float fieldPrefix) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("metric", deviceType);
        if (fieldPrefix < 0) {
            fieldPrefix = 0;
        }
        properties.put("value", fieldPrefix);

        return MessageBuilder.buildCommonRtmcMessage("P-E-3-Oil", "Oil", properties, rtemData);

    }
}
