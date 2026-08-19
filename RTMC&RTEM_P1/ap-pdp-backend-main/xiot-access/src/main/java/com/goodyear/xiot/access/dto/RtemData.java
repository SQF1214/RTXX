package com.goodyear.xiot.access.dto;

import lombok.Data;

@Data
public class RtemData {
    //unbalance -Unbalance
    private String Pul_TR405_AB_PM1000_Current_unbalance;
    private String Pul_TR405_AB_PM1000_Voltage_unbalance;
    private String Pul_TR404_AB_PM1000_Current_unbalance;
    private String Pul_TR404_AB_PM1000_Voltage_unbalance;
    private String Pul_TR402_AB_PM3000_Current_unbalance;
    private String Pul_TR402_AB_PM3000_Voltage_unbalance;
    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Current_unbalance;
    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_Voltage_unbalance;
    // floor
    private String Pul_Mixer4_Floor1_Humidity_AB_CL_RH;
    private String Pul_Mixer4_Floor1_Temperature_AB_CL_T;
    private String Pul_Mixer4_Floor2_Humidity_AB_CL_RH;
    private String Pul_Mixer4_Floor2_Temperature_AB_CL_T;
    private String Pul_Mixer4_Floor3_Humidity_AB_CL_RH;
    private String Pul_Mixer4_Floor3_Temperature_AB_CL_T;


    //P-M-4-CA-1
    private String Pul_CA09_MIXING_Mixer4_AB_CL_CA_Totalizer;
    private String Pul_CA09_MIXING_Mixer4_AB_CL_CA_Flowrate;
    //P-M-4-CA-2
    private String Pul_Mixer4_CA_Pipeline_AB_CL_Totalizer;
    private String Pul_Mixer4_CA_Pipeline_AB_CL_Flowrate;

    //P-M-4-STEAM-TCU
    private String Pul_Mixer4_TCU_Steam_AB_CL_Flowrate;
    //P-M-4-STEAM-TCUTotal
    private String Pul_Mixer4_TCU_Steam_AB_CL_Totalizer;


    private String Pul_TR402_AB_PM3000_kWh_E0;
    private String Pul_TR402_AB_PM3000_kWh_E3;
    private String Pul_TR402_AB_PM3000_kWh_E6;
    private String Pul_TR402_AB_PM3000_kWh_E9;
    private String Pul_TR402_AB_PM3000_V1;
    private String Pul_TR402_AB_PM3000_V2;
    private String Pul_TR402_AB_PM3000_V3;
    private String Pul_TR402_AB_PM3000_I1;
    private String Pul_TR402_AB_PM3000_I2;
    private String Pul_TR402_AB_PM3000_I3;




    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V1;
    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V2;
    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_V3;
    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I1;
    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I2;
    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_I3;
    private String Pul_TR401_MIXING_CONTROLROOM4_4HV2_AB_CL_Elec_kWh;


    private String Pul_TR404_AB_PM1000_V1;
    private String Pul_TR404_AB_PM1000_V2;
    private String Pul_TR404_AB_PM1000_V3;
    private String Pul_TR404_AB_PM1000_I1;
    private String Pul_TR404_AB_PM1000_I2;
    private String Pul_TR404_AB_PM1000_I3;
    private String Pul_TR404_AB_PM1000_kWh;


    private String Pul_TR405_AB_PM1000_kWh;
    private String Pul_TR405_AB_PM1000_V1;
    private String Pul_TR405_AB_PM1000_V2;
    private String Pul_TR405_AB_PM1000_V3;
    private String Pul_TR405_AB_PM1000_I1;
    private String Pul_TR405_AB_PM1000_I2;
    private String Pul_TR405_AB_PM1000_I3;

    private String equipment;
    private String timestampUTC;
}
