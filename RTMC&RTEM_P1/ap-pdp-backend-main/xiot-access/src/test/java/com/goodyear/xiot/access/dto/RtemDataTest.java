package com.goodyear.xiot.access.dto;

import org.junit.Test;

import static org.junit.Assert.*;

public class RtemDataTest {

    @Test
    public void testGettersAndSetters() {
        RtemData rtemData = new RtemData();
        
        // 设置测试值
        rtemData.setEquipment("testEquipment");
        rtemData.setTimestampUTC("2023-01-01T10:00:00Z");
        rtemData.setPul_TR402_AB_PM3000_kWh_E0("100");
        rtemData.setPul_TR402_AB_PM3000_kWh_E3("101");
        rtemData.setPul_TR402_AB_PM3000_kWh_E6("102");
        rtemData.setPul_TR402_AB_PM3000_kWh_E9("103");
        rtemData.setPul_TR402_AB_PM3000_V1("220.1");
        rtemData.setPul_TR402_AB_PM3000_V2("220.2");
        rtemData.setPul_TR402_AB_PM3000_V3("220.3");
        rtemData.setPul_TR402_AB_PM3000_I1("10.1");
        rtemData.setPul_TR402_AB_PM3000_I2("10.2");
        rtemData.setPul_TR402_AB_PM3000_I3("10.3");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1("230.1");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V2("230.2");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V3("230.3");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I1("15.1");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I2("15.2");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I3("15.3");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_kWh("200");
        rtemData.setPul_TR404_AB_PM1000_V1("240.1");
        rtemData.setPul_TR404_AB_PM1000_V2("240.2");
        rtemData.setPul_TR404_AB_PM1000_V3("240.3");
        rtemData.setPul_TR404_AB_PM1000_I1("20.1");
        rtemData.setPul_TR404_AB_PM1000_I2("20.2");
        rtemData.setPul_TR404_AB_PM1000_I3("20.3");
        rtemData.setPul_TR404_AB_PM1000_kWh("300");
        rtemData.setPul_TR405_AB_PM1000_kWh("400");
        rtemData.setPul_TR405_AB_PM1000_V1("250.1");
        rtemData.setPul_TR405_AB_PM1000_V2("250.2");
        rtemData.setPul_TR405_AB_PM1000_V3("250.3");
        rtemData.setPul_TR405_AB_PM1000_I1("25.1");
        rtemData.setPul_TR405_AB_PM1000_I2("25.2");
        rtemData.setPul_TR405_AB_PM1000_I3("25.3");
        rtemData.setPul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer("500");
        rtemData.setPul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate("600");
        rtemData.setPul_Mixer4_CA_Pipeline_AB_CL_Totalizer("700");
        rtemData.setPul_Mixer4_CA_Pipeline_AB_CL_Flowrate("800");
        rtemData.setPul_Mixer4_TCU_Steam_AB_CL_Flowrate("900");
        rtemData.setPul_Mixer4_TCU_Steam_AB_CL_Totalizer("1000");
        rtemData.setPul_Mixer4_Floor1_Humidity_AB_CL_RH("45");
        rtemData.setPul_Mixer4_Floor1_Temperature_AB_CL_T("25");
        rtemData.setPul_Mixer4_Floor2_Humidity_AB_CL_RH("50");
        rtemData.setPul_Mixer4_Floor2_Temperature_AB_CL_T("26");
        rtemData.setPul_Mixer4_Floor3_Humidity_AB_CL_RH("55");
        rtemData.setPul_Mixer4_Floor3_Temperature_AB_CL_T("27");
        rtemData.setPul_TR405_AB_PM1000_Current_unbalance("1.5");
        rtemData.setPul_TR405_AB_PM1000_Voltage_unbalance("2.5");
        rtemData.setPul_TR404_AB_PM1000_Current_unbalance("1.6");
        rtemData.setPul_TR404_AB_PM1000_Voltage_unbalance("2.6");
        rtemData.setPul_TR402_AB_PM3000_Current_unbalance("1.7");
        rtemData.setPul_TR402_AB_PM3000_Voltage_unbalance("2.7");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Current_unbalance("1.8");
        rtemData.setPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Voltage_unbalance("2.8");
        
        // 验证Getter方法
        assertEquals("testEquipment", rtemData.getEquipment());
        assertEquals("2023-01-01T10:00:00Z", rtemData.getTimestampUTC());
        assertEquals("100", rtemData.getPul_TR402_AB_PM3000_kWh_E0());
        assertEquals("101", rtemData.getPul_TR402_AB_PM3000_kWh_E3());
        assertEquals("102", rtemData.getPul_TR402_AB_PM3000_kWh_E6());
        assertEquals("103", rtemData.getPul_TR402_AB_PM3000_kWh_E9());
        assertEquals("220.1", rtemData.getPul_TR402_AB_PM3000_V1());
        assertEquals("220.2", rtemData.getPul_TR402_AB_PM3000_V2());
        assertEquals("220.3", rtemData.getPul_TR402_AB_PM3000_V3());
        assertEquals("10.1", rtemData.getPul_TR402_AB_PM3000_I1());
        assertEquals("10.2", rtemData.getPul_TR402_AB_PM3000_I2());
        assertEquals("10.3", rtemData.getPul_TR402_AB_PM3000_I3());
        assertEquals("230.1", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1());
        assertEquals("230.2", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V2());
        assertEquals("230.3", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V3());
        assertEquals("15.1", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I1());
        assertEquals("15.2", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I2());
        assertEquals("15.3", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I3());
        assertEquals("200", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_kWh());
        assertEquals("240.1", rtemData.getPul_TR404_AB_PM1000_V1());
        assertEquals("240.2", rtemData.getPul_TR404_AB_PM1000_V2());
        assertEquals("240.3", rtemData.getPul_TR404_AB_PM1000_V3());
        assertEquals("20.1", rtemData.getPul_TR404_AB_PM1000_I1());
        assertEquals("20.2", rtemData.getPul_TR404_AB_PM1000_I2());
        assertEquals("20.3", rtemData.getPul_TR404_AB_PM1000_I3());
        assertEquals("300", rtemData.getPul_TR404_AB_PM1000_kWh());
        assertEquals("400", rtemData.getPul_TR405_AB_PM1000_kWh());
        assertEquals("250.1", rtemData.getPul_TR405_AB_PM1000_V1());
        assertEquals("250.2", rtemData.getPul_TR405_AB_PM1000_V2());
        assertEquals("250.3", rtemData.getPul_TR405_AB_PM1000_V3());
        assertEquals("25.1", rtemData.getPul_TR405_AB_PM1000_I1());
        assertEquals("25.2", rtemData.getPul_TR405_AB_PM1000_I2());
        assertEquals("25.3", rtemData.getPul_TR405_AB_PM1000_I3());
        assertEquals("500", rtemData.getPul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer());
        assertEquals("600", rtemData.getPul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate());
        assertEquals("700", rtemData.getPul_Mixer4_CA_Pipeline_AB_CL_Totalizer());
        assertEquals("800", rtemData.getPul_Mixer4_CA_Pipeline_AB_CL_Flowrate());
        assertEquals("900", rtemData.getPul_Mixer4_TCU_Steam_AB_CL_Flowrate());
        assertEquals("1000", rtemData.getPul_Mixer4_TCU_Steam_AB_CL_Totalizer());
        assertEquals("45", rtemData.getPul_Mixer4_Floor1_Humidity_AB_CL_RH());
        assertEquals("25", rtemData.getPul_Mixer4_Floor1_Temperature_AB_CL_T());
        assertEquals("50", rtemData.getPul_Mixer4_Floor2_Humidity_AB_CL_RH());
        assertEquals("26", rtemData.getPul_Mixer4_Floor2_Temperature_AB_CL_T());
        assertEquals("55", rtemData.getPul_Mixer4_Floor3_Humidity_AB_CL_RH());
        assertEquals("27", rtemData.getPul_Mixer4_Floor3_Temperature_AB_CL_T());
        assertEquals("1.5", rtemData.getPul_TR405_AB_PM1000_Current_unbalance());
        assertEquals("2.5", rtemData.getPul_TR405_AB_PM1000_Voltage_unbalance());
        assertEquals("1.6", rtemData.getPul_TR404_AB_PM1000_Current_unbalance());
        assertEquals("2.6", rtemData.getPul_TR404_AB_PM1000_Voltage_unbalance());
        assertEquals("1.7", rtemData.getPul_TR402_AB_PM3000_Current_unbalance());
        assertEquals("2.7", rtemData.getPul_TR402_AB_PM3000_Voltage_unbalance());
        assertEquals("1.8", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Current_unbalance());
        assertEquals("2.8", rtemData.getPul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Voltage_unbalance());
    }

    @Test
    public void testDefaultValues() {
        RtemData rtemData = new RtemData();
        
        // 验证默认值
        assertNull(rtemData.getEquipment());
        assertNull(rtemData.getTimestampUTC());
        assertNull(rtemData.getPul_TR402_AB_PM3000_kWh_E0());
        assertNull(rtemData.getPul_TR402_AB_PM3000_kWh_E3());
        assertNull(rtemData.getPul_TR402_AB_PM3000_kWh_E6());
        assertNull(rtemData.getPul_TR402_AB_PM3000_kWh_E9());
        // 可以添加更多字段的验证
    }

    @Test
    public void testToString() {
        RtemData rtemData = new RtemData();
        rtemData.setEquipment("testEquipment");
        rtemData.setTimestampUTC("2023-01-01T10:00:00Z");
        
        // 验证toString不为空
        assertNotNull(rtemData.toString());
        assertTrue(rtemData.toString().contains("testEquipment"));
        assertTrue(rtemData.toString().contains("2023-01-01T10:00:00Z"));
    }
}