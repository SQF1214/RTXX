package com.goodyear.xiot.system.srv.web.frontend.log.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 日志表 
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotSystemLog extends Model<XiotSystemLog> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 操作
     */
    private String operation;

    /**
     * 耗时
     */
    private String time;

    /**
     * 方法
     */
    private String method;

    /**
     * 参数
     */
    private String params;

    /**
     * ip
     */
    private String ip;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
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

    @Override
    public Serializable pkVal() {
        return this.id;
    }

}
