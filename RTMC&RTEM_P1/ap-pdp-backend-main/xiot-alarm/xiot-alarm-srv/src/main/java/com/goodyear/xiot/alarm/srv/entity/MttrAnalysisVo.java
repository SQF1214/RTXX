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
 * MTTR分析
 * </p>
 */
@Data
public class MttrAnalysisVo {
    /**
     * 班组名称
     */
    private String teamName;

    /**
     * 报警恢复时长
     */
    private Long recoverySecond;
    /**
     * 次数
     */
    private int count;
    /**
     * 报警恢复时长均值
     */
    private String avgRecoverySecond;


}
