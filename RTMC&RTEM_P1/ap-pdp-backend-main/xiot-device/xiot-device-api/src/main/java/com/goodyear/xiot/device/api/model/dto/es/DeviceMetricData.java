package com.goodyear.xiot.device.api.model.dto.es;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Date;

@Data
public class DeviceMetricData {
    // ES元数据
    private String id; // 对应ES中的_id
    private float score; // 相关性得分

    // 业务数据
    private String area;
    private String subPartName;
    private String metric;
    private String plant;
    private String mu;
    private String equipmentName;
    private String deviceNo;
    private String  value;
    private Date dateTime;
    private String equipmentPartName;
    private String productNo;
    private Long timestamp;
    private Integer lineInProd;
}