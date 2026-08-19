package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/10/19 16:06
 **/
@Data
public class PsMonitorPosVo {
    private String posId;

    private String posName;

    private String monitorObj;

    private String monitorIndex;

    private String nodeId;
    
    private String nodeCode;

    private Double posX;

    private Double posY;

    private Double lon;

    private Double lat;

    private Long monitorRangeId;

    private String streetName;

    private String road;

    private String description;

    private LocalDateTime createTime;

    private String remark;

    private Float y0000z;

    private Float y0000h;

    private String systemtype;

    private String monitorRangeName;

    private Long deviceSum;

    private String username;

    private List<Map<String, Object>> azxx;

    private Long createBy;

    private Long tagRelId;


}
