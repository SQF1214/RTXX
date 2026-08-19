package com.goodyear.xiot.device.srv.web.es.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class ElectricityDataDTO {
    @JsonProperty("DateTime")
    private Date dateTime;
    private String area;
    private String deviceNo;
    private String equipmentName;
    private String equipmentPartName;
    private String metric;
    private String mu;
    private String plant;
    private String productNo;
    private String subPartName;
    private Long timestamp;
    private BigDecimal value;
}