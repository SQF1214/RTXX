package com.goodyear.xiot.system.srv.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 用户告警权限表
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("user_alert_permission")
@ApiModel(value="user_alert_permission对象", description="设备主页告警关闭表")
public class UserAlertPermission extends Model<UserAlertPermission> {

    private static final long serialVersionUID = 1L;

    /**
     * 自增主键ID
     */
    @ApiModelProperty(value = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 是否告警
     */
    private Integer isAlert;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }
}
