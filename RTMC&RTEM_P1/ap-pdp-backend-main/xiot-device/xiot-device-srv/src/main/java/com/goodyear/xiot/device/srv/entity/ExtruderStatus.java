package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 挤出机停机数据表
 */
@TableName("extruder_status")
@Getter
@Setter
public class ExtruderStatus extends Model<ExtruderStatus> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "挤出机停机数据表id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "挤出机生产编号")
    private String pcode;

    @ApiModelProperty(value = "生产速度")
    private String prodSpeedTakeaway;

    @ApiModelProperty(value = "设备编号")
    private String deviceNo;

    @ApiModelProperty(value = "挤出机状态0停机1开机")
    private String LineInProd;

    @ApiModelProperty(value = "停机时长")
    private Long downSeconds;

    @ApiModelProperty(value = "开始停机时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startTime;

    @ApiModelProperty(value = "结束停机时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime endTime;

    @ApiModelProperty(value = "产出编号")
    private String productNo;


    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
