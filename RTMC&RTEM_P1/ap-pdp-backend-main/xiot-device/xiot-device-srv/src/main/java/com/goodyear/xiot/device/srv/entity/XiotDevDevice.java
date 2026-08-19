package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 设备表
 * </p>
 *
 * @author 余卫青
 * @since 2022-02-10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("xiot_dev_device")
@ApiModel(value = "XiotDevDevice对象", description = "设备表")
public class XiotDevDevice extends Model<XiotDevDevice> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "对应xiot_dev_prod主键")
    private Long prodId;

    @ApiModelProperty(value = "对应xiot_dev_device主键")
    private Long gatewayId;

    @ApiModelProperty(value = "设备名称")
    private String devName;

    @ApiModelProperty(value = "设备编号")
    private String devNo;

    @ApiModelProperty(value = "设备秘钥")
    private String devKey;

    @ApiModelProperty(value = "地图中心点，json字符串，{type, x, y, z}")
    private String position;

    @ApiModelProperty(value = "设备状态: 1:在线 2:离线")
    private String status;

    @ApiModelProperty(value = "逻辑删除标志 0：未删除 1：已删除")
    @TableLogic
    private String isDelete;

    @ApiModelProperty(value = "设备说明")
    private String remark;

    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updateTime;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "是否激活 0：未激活 1：已激活")
    private String isEnabled;

    @ApiModelProperty(value = "位置备注")
    private String posRemark;

    @ApiModelProperty(value = "监测点位编号")
    private String posId;

    @ApiModelProperty("安装日期")
    private LocalDate reportDate;

    /**
     * json类型的数据库字段
     */
    @ApiModelProperty(value = "额外的字段数据")
    private String extraFields;

    @ApiModelProperty("是否在防汛白名单里面 0 不是 1 是")
    private String isStartfx;

    @ApiModelProperty("是否在校时白名单里面 0 不是 1 是")
    private String isTiming;

    @ApiModelProperty("资产编码")
    private String assetCode;

    @ApiModelProperty("是否利旧 0 否  1 是")
    private String isLj;
    @ApiModelProperty("中山：设备入网方式")
    private String devAccessMode;
    @ApiModelProperty("sim卡编号")
    private String simNum;
    @ApiModelProperty("运营商")
    private String operator;


    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
