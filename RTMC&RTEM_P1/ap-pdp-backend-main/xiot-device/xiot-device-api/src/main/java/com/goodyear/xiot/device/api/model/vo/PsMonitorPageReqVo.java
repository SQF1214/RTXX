package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/12 17:30
 **/
@Data
public class PsMonitorPageReqVo {
    private String keyword;
    private String posName;
    private List<String> systemtype;
    private Long monitorRangeId;
    //下面两个条件一次只能存在一个
    private Long inTagId;
    private Long notInTagId;
    private List<Long> tagIds;
}
