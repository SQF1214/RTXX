package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 报警配置表
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class AlarmConfiguration extends Model<AlarmConfiguration> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "alarm_con_id", type = IdType.AUTO)
    private Long alarmConId;

    /**
     * 类型 011：单值，021：差值，031：电压三项不平衡，032：电流三项不平衡，041：采集故障 051：多级
     */
    private String type;

    /**
     * 名称
     */
    private String name;

    /**
     * 描述
     */
    private String description;

    /**
     * 级别 1:一般  2:严重
     */
    private String level;

    /**
     * 是否启用 true：是 false：否
     */
    private Boolean isEnabled;

    /**
     * 是否多级 true：是 false：否
     */
    private Boolean isMultilevel;

    /**
     * 报警恢复时长（分钟）
     */
    private String alarmRecoveryTime;

    /**
     * 子部件ID
     */
    private String subPartId;

    /**
     * 报警收敛_持续时长（分钟）
     */
    private String convergenceDuration;

    /**
     * 报警收敛_次数
     */
    private String convergenceCount;

    /**
     * 报警通知配置id
     */
    private Long noticeConfigurationId;

    /**
     * 报警通知配置名称
     */
    @TableField(exist = false)
    private String noticeConfigurationName;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    //子表
    @TableField(exist = false)
    private List<AlarmConfigurationDetails> alarmConfigurationDetailsList;

    @Override
    protected Serializable pkVal() {
        return this.alarmConId;
    }

}
