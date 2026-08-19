package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 报警记录表
 * </p>
 * @author TT
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class AlarmLog extends Model<AlarmLog> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "alarm_log_id", type = IdType.AUTO)
    private Long alarmLogId;

    /**
     * 报警配置id
     */
    private Long alarmConId;
    /**
     * 级别 1:一般  2:严重
     */
    private String level;
    /**
     * 状态  1：待确认，2：已确认，3：待关闭，4：已关闭
     */
    private String status;
    /**
     * 报警数据
     */
    private String alarmData;
    /**
     * 故障模式id
     */
    private Long failureModeId;
    /**
     * 用户Id
     */
    private Long userId;

    /**
     * 用户名称
     */
    private String userName;

    @TableField(exist = false)
    private String alarmName;
    /**
     * 区域
     */
    @TableField(exist = false)
    private String area;
    /**
     * 设备名称
     */
    @TableField(exist = false)
    private String equipmentName;
    /**
     * 部件名称
     */
    @TableField(exist = false)
    private String equipmentPartName;
    /**
     * 子部件名称
     */
    @TableField(exist = false)
    private String subPartName;
    @TableField(exist = false)
    private String subPartId;
    @TableField(exist = false)
    private String pictureUrl;
    // 阈值详情
    @TableField(exist = false)
    private String description;

    @TableField(exist = false)
    private String duration;
    @TableField(exist = false)
    private Long recoverySecond;
    @TableField(exist = false)

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime alarTime;
    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 报警恢复时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime recoveryTime;

    @Override
    protected Serializable pkVal() {
        return this.alarmLogId;
    }

}
