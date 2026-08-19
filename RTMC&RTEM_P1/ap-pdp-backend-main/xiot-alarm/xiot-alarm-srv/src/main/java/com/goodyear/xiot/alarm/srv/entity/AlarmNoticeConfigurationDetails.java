package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.models.auth.In;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 报警通知配置详情表
 * </p>
 * @author TT
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class AlarmNoticeConfigurationDetails extends Model<AlarmNoticeConfigurationDetails> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "notice_configuration_details_id", type = IdType.AUTO)
    private Long noticeConfigurationDetailsId;

    /**
     * 报警通知配置id
     */
    @NotNull
    private Long noticeConfigurationId;
    /**
     * 名称
     */
    private String noticeConfigurationDetailsName;
    /**
     * 级别 1:一般  2:严重
     */
    private String noticeConfigurationDetailsLevel;
    /**
     * 持续时间（单位：分钟）
     */
    private Integer noticeConfigurationDetailsDuration;
    /**
     * 包含角色
     */
    private String noticeConfigurationDetailsRoles;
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

    @Override
    protected Serializable pkVal() {
        return this.noticeConfigurationDetailsId;
    }

}
