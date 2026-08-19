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
import java.time.LocalDateTime;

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
@TableName("xiot_dev_region")
@ApiModel(value = "XiotDevRegion对象", description = "区域表")
public class XiotDevRegion extends Model<XiotDevRegion> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键")
    @TableId(value = "region_id", type = IdType.AUTO)
    private Long regionId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "省与直辖市")
    private String province;

    @ApiModelProperty(value = "市")
    private String city;

    @ApiModelProperty(value = "区县")
    private String district;

    @ApiModelProperty(value = "街道与镇")
    private String street;

    @ApiModelProperty(value = "社区")
    private String community;

    @ApiModelProperty(value = "地图中心点，json字符串，{type, x, y, z}")
    private String mapCenter;

    @ApiModelProperty(value = "区域名称")
    private String regionName;

    @ApiModelProperty(value = "创建时的用户id")
    private Long createUser;

    @ApiModelProperty(value = "更新时的用户名")
    private Long updateUser;

    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updateTime;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;

    @Override
    protected Serializable pkVal() {
        return this.regionId;
    }

}
