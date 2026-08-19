package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 设备检测片区表
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@ApiModel(value = "PsMonitorRange对象", description = "设备检测片区表")
public class PsMonitorRange extends Model<PsMonitorRange> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "片区设置的唯一编号")
    @TableId(value = "monitor_range_id", type = IdType.AUTO)
    private Long monitorRangeId;

    @ApiModelProperty(value = "父片区编号")
    private Long rangeParentId;

    @ApiModelProperty(value = "片区类型，辅助查找的一个字段")
    private String rangeType;

    @ApiModelProperty(value = "监测片区中文名称")
    private String monitorRangeName;

    @ApiModelProperty(value = "片区面积，单位km2")
    private Double area;

    @ApiModelProperty(value = "监测片区的创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "监测片区的修改时间")
    private LocalDateTime updateTime;

    private Long createBy;


    @Override
    protected Serializable pkVal() {
        return this.monitorRangeId;
    }

}
