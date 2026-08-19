package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 标签关系表表
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("xiot_dev_perms")
@ApiModel(value = "XiotDevPerms对象", description = "权限控制表")
public class XiotDevPerms extends Model<XiotDevPerms> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "用户ID-用户组Id、用户Id")
    private Long userId;

    @ApiModelProperty(value = "用户类型 用户组、用户")
    private String userType;

    @ApiModelProperty(value = "权限控制项ID - 产品id、设备id")
    private Long permId;

    @ApiModelProperty(value = "控制项目类型 product、device")
    private String permType;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
