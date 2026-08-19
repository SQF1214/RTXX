package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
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
 * 设备检测点位表
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@ApiModel(value = "PsMonitorPos对象", description = "设备检测点位表")
public class PsMonitorPos extends Model<PsMonitorPos> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "安装时定点设置的编号")
    @TableId
    private String posId;

    @ApiModelProperty(value = "监测点位名称")
    private String posName;

    @ApiModelProperty(value = "监测对象")
    private String monitorObj;

    @ApiModelProperty(value = "监测指标")
    private String monitorIndex;

    @ApiModelProperty(value = "所在雨水口、检查井、排水口、排水泵站、截流设施、调蓄池或溢流堰等设施的编码")
    private String nodeId;

    @ApiModelProperty("设施对象标识码")
    private String nodeCode;

    @ApiModelProperty(value = "平面坐标X")
    @TableField("posX")
    private Double posX;

    @ApiModelProperty(value = "平面坐标Y")
    @TableField("posY")
    private Double posY;

    @ApiModelProperty(value = "经度")
    private Double lon;

    @ApiModelProperty(value = "纬度")
    private Double lat;

    @ApiModelProperty(value = "点位所属的监测片区ID")
    @TableField("monitor_range_id")
    private Long monitorRangeId;

    @ApiModelProperty(value = "设备所在的街镇")
    private String streetName;

    @ApiModelProperty(value = "设备所在的道路")
    private String road;

    @ApiModelProperty(value = "监测点周边情况描述")
    private String description;

    @ApiModelProperty(value = "监测点位的创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "监测点位的修改时间")
    private LocalDateTime updateTime;

    @ApiModelProperty(value = "相关事项说明")
    private String remark;

    @TableLogic
    private String isDelete;

    @ApiModelProperty("珠基高程修正值")
    private Float y0000z;

    @ApiModelProperty(value = "黄基高程修正值")
    private Float y0000h;

    @ApiModelProperty(value = "创建人")
    private Long createBy;


    @Override
    protected Serializable pkVal() {
        return this.posId;
    }

}
