package com.goodyear.xiot.access.dto;

import org.junit.Test;

import static org.junit.Assert.*;

public class ExtRtmcDataTest {

    @Test
    public void testGettersAndSetters() {
        ExtRtmcData extRtmcData = new ExtRtmcData();
        
        // 设置测试值
        extRtmcData.setTimestamp("2023-01-01T10:00:00");
        extRtmcData.setHydrualicStationTemperature(35.5f);
        extRtmcData.setE43CabinetIncomingVoltageA(220.1f);
        extRtmcData.setE43CabinetIncomingVoltageB(220.2f);
        extRtmcData.setE43CabinetIncomingVoltageC(220.3f);
        extRtmcData.setE42CabinetIncomingVoltageA(230.1f);
        extRtmcData.setE42CabinetIncomingVoltageB(230.2f);
        extRtmcData.setE42CabinetIncomingVoltageC(230.3f);
        extRtmcData.setCooling_line_conveyor_speed(10.5f);
        extRtmcData.setDecline_conveyor_speed(11.5f);
        extRtmcData.setDiverter_conveyor_speed(12.5f);
        extRtmcData.setLmac2c_conveyor_speed(13.5f);
        extRtmcData.setOverhead_conveyor_speed(14.5f);
        extRtmcData.setWind_up_approach_conveyor_speed(15.5f);
        extRtmcData.setBtm_ext_gearbox_oil_flow(20.5f);
        extRtmcData.setLower_mid_ext_gearbox_oil_flow(21.5f);
        extRtmcData.setUpper_mid_ext_gearbox_oil_flow(22.5f);
        extRtmcData.setTop_ext_gearbox_oil_flow(23.5f);
        extRtmcData.setBtm_ext_gearbox_oil_pressure(30.5f);
        extRtmcData.setLower_mid_ext_gearbox_oil_pressure(31.5f);
        extRtmcData.setUpper_mid_ext_gearbox_oil_pressure(32.5f);
        extRtmcData.setTop_ext_gearbox_oil_pressure(33.5f);
        
        // 验证Getter方法
        assertEquals("2023-01-01T10:00:00", extRtmcData.getTimestamp());
        assertEquals(35.5f, extRtmcData.getHydrualicStationTemperature(), 0.001f);
        assertEquals(220.1f, extRtmcData.getE43CabinetIncomingVoltageA(), 0.001f);
        assertEquals(220.2f, extRtmcData.getE43CabinetIncomingVoltageB(), 0.001f);
        assertEquals(220.3f, extRtmcData.getE43CabinetIncomingVoltageC(), 0.001f);
        assertEquals(230.1f, extRtmcData.getE42CabinetIncomingVoltageA(), 0.001f);
        assertEquals(230.2f, extRtmcData.getE42CabinetIncomingVoltageB(), 0.001f);
        assertEquals(230.3f, extRtmcData.getE42CabinetIncomingVoltageC(), 0.001f);
        assertEquals(10.5f, extRtmcData.getCooling_line_conveyor_speed(), 0.001f);
        assertEquals(11.5f, extRtmcData.getDecline_conveyor_speed(), 0.001f);
        assertEquals(12.5f, extRtmcData.getDiverter_conveyor_speed(), 0.001f);
        assertEquals(13.5f, extRtmcData.getLmac2c_conveyor_speed(), 0.001f);
        assertEquals(14.5f, extRtmcData.getOverhead_conveyor_speed(), 0.001f);
        assertEquals(15.5f, extRtmcData.getWind_up_approach_conveyor_speed(), 0.001f);
        assertEquals(20.5f, extRtmcData.getBtm_ext_gearbox_oil_flow(), 0.001f);
        assertEquals(21.5f, extRtmcData.getLower_mid_ext_gearbox_oil_flow(), 0.001f);
        assertEquals(22.5f, extRtmcData.getUpper_mid_ext_gearbox_oil_flow(), 0.001f);
        assertEquals(23.5f, extRtmcData.getTop_ext_gearbox_oil_flow(), 0.001f);
        assertEquals(30.5f, extRtmcData.getBtm_ext_gearbox_oil_pressure(), 0.001f);
        assertEquals(31.5f, extRtmcData.getLower_mid_ext_gearbox_oil_pressure(), 0.001f);
        assertEquals(32.5f, extRtmcData.getUpper_mid_ext_gearbox_oil_pressure(), 0.001f);
        assertEquals(33.5f, extRtmcData.getTop_ext_gearbox_oil_pressure(), 0.001f);
    }

    @Test
    public void testDefaultValues() {
        ExtRtmcData extRtmcData = new ExtRtmcData();
        
        // 验证默认值
        assertNull(extRtmcData.getTimestamp());
        assertEquals(0.0f, extRtmcData.getHydrualicStationTemperature(), 0.001f);
        assertEquals(0.0f, extRtmcData.getE43CabinetIncomingVoltageA(), 0.001f);
        assertEquals(0.0f, extRtmcData.getE43CabinetIncomingVoltageB(), 0.001f);
        assertEquals(0.0f, extRtmcData.getE43CabinetIncomingVoltageC(), 0.001f);
        assertEquals(0.0f, extRtmcData.getE42CabinetIncomingVoltageA(), 0.001f);
        assertEquals(0.0f, extRtmcData.getE42CabinetIncomingVoltageB(), 0.001f);
        assertEquals(0.0f, extRtmcData.getE42CabinetIncomingVoltageC(), 0.001f);
        assertEquals(0.0f, extRtmcData.getCooling_line_conveyor_speed(), 0.001f);
        assertEquals(0.0f, extRtmcData.getDecline_conveyor_speed(), 0.001f);
        assertEquals(0.0f, extRtmcData.getDiverter_conveyor_speed(), 0.001f);
        assertEquals(0.0f, extRtmcData.getLmac2c_conveyor_speed(), 0.001f);
        assertEquals(0.0f, extRtmcData.getOverhead_conveyor_speed(), 0.001f);
        assertEquals(0.0f, extRtmcData.getWind_up_approach_conveyor_speed(), 0.001f);
        assertEquals(0.0f, extRtmcData.getBtm_ext_gearbox_oil_flow(), 0.001f);
        assertEquals(0.0f, extRtmcData.getLower_mid_ext_gearbox_oil_flow(), 0.001f);
        assertEquals(0.0f, extRtmcData.getUpper_mid_ext_gearbox_oil_flow(), 0.001f);
        assertEquals(0.0f, extRtmcData.getTop_ext_gearbox_oil_flow(), 0.001f);
        assertEquals(0.0f, extRtmcData.getBtm_ext_gearbox_oil_pressure(), 0.001f);
        assertEquals(0.0f, extRtmcData.getLower_mid_ext_gearbox_oil_pressure(), 0.001f);
        assertEquals(0.0f, extRtmcData.getUpper_mid_ext_gearbox_oil_pressure(), 0.001f);
        assertEquals(0.0f, extRtmcData.getTop_ext_gearbox_oil_pressure(), 0.001f);
    }

    @Test
    public void testToString() {
        ExtRtmcData extRtmcData = new ExtRtmcData();
        extRtmcData.setTimestamp("2023-01-01T10:00:00");
        extRtmcData.setHydrualicStationTemperature(35.5f);
        
        // 验证toString不为空
        assertNotNull(extRtmcData.toString());
        assertTrue(extRtmcData.toString().contains("2023-01-01T10:00:00"));
        assertTrue(extRtmcData.toString().contains("35.5"));
    }
}