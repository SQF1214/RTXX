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
 * 报警通知配置表
 * </p>
 * @author TT
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class AlarmNoticeConfiguration extends Model<AlarmNoticeConfiguration> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "notice_configuration_id", type = IdType.AUTO)
    private Long noticeConfigurationId;

    /**
     * 类型 rtmc/rtem
     */
    private String noticeConfigurationType;
    /**
     * 名称
     */
    private String noticeConfigurationName;
    /**
     * 描述
     */
    private String noticeConfigurationDescription;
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
        return this.noticeConfigurationId;
    }

}
