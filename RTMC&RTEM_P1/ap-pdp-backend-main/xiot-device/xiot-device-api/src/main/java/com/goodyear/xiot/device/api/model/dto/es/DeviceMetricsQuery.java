package com.goodyear.xiot.device.api.model.dto.es;


import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class DeviceMetricsQuery {
    // 时间范围条件
    private Date startTime;
    private Date endTime;

    // 筛选条件
    private String area;
    private String subPartName;
    private String metric;
    private String plant;
    private String mu;
    private String equipmentName;
    private String deviceNo;
    private Double minValue;
    private Double maxValue;
    private String productNo;

    private Long startTimestamp;
    private Long endTimestamp;
    // 分页排序
    private Integer pageNumber = 1;
    private Integer pageSize = 10;
    private String sortField = "timestamp";
    private Boolean sortAscending = false;

    // 聚合字段
    private List<String> aggregationFields;
}
