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
 * 报警控制表
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class AlarmControl extends Model<AlarmControl> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 是否开启检修模式  true:是  false:否
     */
    private Boolean status;

    /**
     * 设备名称
     */
    private String equipmentName;

    /**
     * 最新开启时间
     */
    private LocalDateTime lastTrueTime;

    /**
     * 最新关闭时间
     */
    private LocalDateTime lastFalseTime;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
