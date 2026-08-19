package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.io.Serializable;
import javax.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p>
 * 故障模式表
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class AlarmFailureMode extends Model<AlarmFailureMode> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "failure_mode_id", type = IdType.AUTO)
    private Long failureModeId;

    /**
     * 故障模式名称
     */
    @NotBlank
    private String failureModeName;

    /**
     * 传感器类型id
     */
    @NotBlank
    private String sensorType;

    /**
     * 故障现象
     */
    private String failureModeDescription;

    /**
     * 维修方式
     */
    private String repairMethod;

    /**
     * 是否删除
     */
    @TableLogic
    private Integer isDeleted;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String sapFunctionalLocation;
    @TableField(exist = false)
    private String subPartName;


    @Override
    protected Serializable pkVal() {
        return this.failureModeId;
    }

}
