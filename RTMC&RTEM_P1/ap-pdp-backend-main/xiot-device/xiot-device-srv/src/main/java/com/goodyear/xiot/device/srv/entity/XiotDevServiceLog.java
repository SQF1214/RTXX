package com.goodyear.xiot.device.srv.entity;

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
 * 服务调用记录表
 * </p>
 *
 * @author 余卫青
 * @since 2022-03-04
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("xiot_dev_service_log")
@ApiModel(value = "XiotDevServiceLog对象", description = "服务调用记录表")
public class XiotDevServiceLog extends Model<XiotDevServiceLog> {

    private static final long serialVersionUID = 1L;

    @TableId
    @ApiModelProperty(value = "追踪id")
    private String traceId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty(value = "服务sign")
    private String serviceSign;

    @ApiModelProperty(value = "输入参数")
    private String inputData;

    @ApiModelProperty(value = "输出参数")
    private String outputData;

    @ApiModelProperty(value = "1 待执行,2 已完成,3 执行异常")
    private Integer type;

    @ApiModelProperty(value = "方便查询用冗余字段")
    private String devNo;

    @ApiModelProperty(value = "方便查询用冗余字段")
    private String prodNo;

    @ApiModelProperty(value = "服务类型： 1 手动下发  2 定时任务下发  3 防汛模式手动开启")
    private Integer srvType;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "完成时间")
    private LocalDateTime completeTime;

    @ApiModelProperty("备注：失败原因")
    private String remark;


    @Override
    protected Serializable pkVal() {
        return this.traceId;
    }

}
