package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class XiotDevTagStatusVo {


    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    private int count;
    private int prodCount;
    //在线数量
    private int statusCount;
    //激活数量
    private int isEnableCount;
}
