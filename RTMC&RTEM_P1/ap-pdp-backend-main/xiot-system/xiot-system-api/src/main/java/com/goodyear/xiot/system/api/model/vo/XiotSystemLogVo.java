package com.goodyear.xiot.system.api.model.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: XiotSystemLogVo
 * @packageName: com.goodyear.xiot.admin.system.dto
 * @description: 返回前端的XiotAdminLog VO类
 * @data: 2020/3/22 8:17 上午
 **/
@Data
@ToString
public class XiotSystemLogVo {

    private Long id;

    private Long userId;

    private String username;

    private String operation;

    private String time;

    private String method;

    private String params;

    private String ip;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /**
     * 租户id
     */
    private Long tenantId;

    /**
     * 日志来源 0:系统管理,1:登录登出,2:数据配置,3:报警配置,4:报警处置,5:手动取消报警,6:其他
     */
    private Short source;

    /**
     * 设备日志-产品id
     */
    private Long prod_id;

    /**
     * 设备日志-产品名称
     */
    private String prod_name;

    /**
     * 设备日志-设备id
     */
    private Long device_id;

    /**
     * 设备日志-设备名称
     */
    private String device_name;

    /**
     * 设备日志-日志类型 0：读取属性
     */
    private Short log_type;

    /**
     * 设备日志-内容
     */
    private String content;

    /**
     * 应用日志-请求路径
     */
    private String request_url;

    /**
     * 应用日志-请求时间
     */
    private LocalDateTime request_time;

    /**
     * 应用日志-请求用户
     */
    private String request_user;

    /**
     * 是否属于业务日志 0:不属于 1:属于
     */
    private Boolean isBusiness;

    /**
     * 角色
     */
    @TableField(exist = false)
    private String roles;
}
