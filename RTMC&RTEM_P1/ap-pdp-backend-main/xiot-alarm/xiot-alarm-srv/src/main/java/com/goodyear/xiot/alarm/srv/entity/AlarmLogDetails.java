package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p>
 * 报警记录详情表
 * </p>
 *
 * @author SPF
 * @since 2025-07-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class AlarmLogDetails extends Model<AlarmLogDetails> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 告警记录id
     */
    @NotNull(message = "主表id 不能为空")
    private Long alarmLogId;

    /**
     * 操作 1：报警产生，2：报警确认，3：报警处置，4:报警恢复，5：报警关闭
     */
    @NotBlank(message = "操作 不能为空")
    private String operate;
    private Integer process;

    /**
     * 用户id
     */
    @NotNull(message = "操作人员 不能为空")
    private Long userId;

    /**
     * 用户名
     */
    private String userName;

    /**
     * 描述
     */
    private String description;

    /**
     * 图片地址
     */
    private String pictureUrl;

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

    // 持续时间
    @TableField(exist = false)
    private Long durationSeconds;
    @TableField(exist = false)
    private String duration;

    @TableField(exist = false)
    private Long failureModeId;
    @TableField(exist = false)
    private String failureModeName;
    @TableField(exist = false)
    private List<Map<String, String>> pictureUrlList;

    @TableField(exist = false)
    private Boolean isCancelAlarm;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
