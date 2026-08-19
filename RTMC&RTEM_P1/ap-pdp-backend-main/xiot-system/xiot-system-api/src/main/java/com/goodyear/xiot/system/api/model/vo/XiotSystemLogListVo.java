package com.goodyear.xiot.system.api.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @program: xiot_platform
 * @description:
 * @author: hcy
 * @create: 2020-04-01 16:40
 */
@Data
public class XiotSystemLogListVo {

    private LocalDateTime startDate;
    private LocalDateTime endDate;
    /**
     * 日志来源 0:系统管理,1:登录登出,2:数据配置,3:报警配置,4:报警处置,5:手动取消报警,6:其他
     */
    private Integer source;

    /**
     * 用户id
     */
    private Long userId;

    //设备日志查询条件
    /**
     * 产品id
     */
    private Long prod_id;

    /**
     * 设备id
     */
    private Long device_id;

    /**
     * 日志类型0：读取属性
     */
    private Integer log_type;

    /**
     * 应用日志查询参数：ip、method 请求用户
     */
    private String keyword;

    /**
     * 是否属于业务日志 0:不属于 1:属于
     */
    private Boolean isBusiness;

    /**
     * 业务类型 rtmc/rtem
     */
    private String businessType;
}
