package com.goodyear.xiot.system.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 班组切换日志表
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class TeamChangeLog extends Model<TeamChangeLog> {

    private static final long serialVersionUID = 1L;

    /**
     * 班组切换日志表id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    /**
     *当前班组id
     */
    private Long teamId;

    /**
     *上次工作班组信息
     */
    private Long laseTeamId;

    /**
     * 上次班组切换日志id
     */
    private Long laseTeamChangeId;

    /**
     *当前班组工作开始时间（创建时间）
     */
    private LocalDateTime startTime;

    /**
     *当前班组工作开始时间（创建时间）
     */
    private LocalDateTime endTime;

    protected Serializable pkVal() {
        return this.id;
    }

}
