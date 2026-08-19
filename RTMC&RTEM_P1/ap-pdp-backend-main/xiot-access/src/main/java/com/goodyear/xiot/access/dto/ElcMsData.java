package com.goodyear.xiot.access.dto;

import lombok.Data;

@Data
public class ElcMsData {
    private String equipment;
    private Number batchNum;
    private Double chargeTime;
    private Double dischargeTime;
    private Double batchEnergy;
    private Number mixerPower;
    private Number compoundRev;
    private String compoundName;
    private Long runNum ;
    private Long timestamp;
}
