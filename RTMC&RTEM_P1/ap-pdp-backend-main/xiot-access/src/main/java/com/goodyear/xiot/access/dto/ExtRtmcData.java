package com.goodyear.xiot.access.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ExtRtmcData {
    private float hydrualicStationTemperature;
    private float e43CabinetIncomingVoltageA;
    private float e43CabinetIncomingVoltageB;
    private float e43CabinetIncomingVoltageC;
    private float e42CabinetIncomingVoltageA;
    private float e42CabinetIncomingVoltageB;
    private float e42CabinetIncomingVoltageC;

    private float decline_conveyor_speed;
    private float lmac2c_conveyor_speed;
    private float diverter_conveyor_speed;
    private float wind_up_approach_conveyor_speed;
    private float overhead_conveyor_speed;
    private float cooling_line_conveyor_speed;


    private float btm_ext_gearbox_oil_flow;
    private float lower_mid_ext_gearbox_oil_flow;
    private float upper_mid_ext_gearbox_oil_flow;
    private float top_ext_gearbox_oil_flow;
    private float btm_ext_gearbox_oil_pressure;
    private float lower_mid_ext_gearbox_oil_pressure;
    private float upper_mid_ext_gearbox_oil_pressure;
    private float top_ext_gearbox_oil_pressure;

    private String timestamp;
}
