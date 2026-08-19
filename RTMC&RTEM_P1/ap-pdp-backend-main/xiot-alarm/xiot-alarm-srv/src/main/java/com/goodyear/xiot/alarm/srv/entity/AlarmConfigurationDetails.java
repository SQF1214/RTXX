package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 报警配置详情表
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class AlarmConfigurationDetails extends Model<AlarmConfigurationDetails> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 告警配置id
     */
    private Long alarmConId;

    /**
     * 传感器ID
     */
    private String sensorId;

    /**
     * 采集点ID
     */
    private String dataPointId;

    /**
     * 表达式（>,<,==,>=,<=，in，out）
     */
    private String trend;

    /**
     * 阈值（一般报警）
     */
    private String threshold;

    /**
     * 阈值（严重报警）
     */
    private String threshold2;

    /**
     * 基准值（电压三项不平衡要用到）
     */
    private String baseLine;

    /**
     * 051：多级  时才会用到，1:一般  2:严重
     */
    private String level;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
