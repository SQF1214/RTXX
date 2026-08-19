package com.goodyear.xiot.device.srv.web.frontend.snapshot;

import lombok.Data;
import java.util.Date;

@Data
public class FaultMetricSource {
    private String area;
    private String subPartName;
    private String metric;
    private String plant;
    private String mu;
    private String equipmentName;
    private String deviceNo;
    private Double value;
    private String dateTime;
    private String equipmentPartName;
    private String productNo;
    private Long timestamp;
}