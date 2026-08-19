package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 挤出机状态数据表
 */
@Data
public class ExtruderData {
    private Long id;
    /**
     * 挤出机生产编号
     */
    private String pcode;
    /**
     * 生产速度
     */
    private String prodSpeedTakeaway;
    /**
     *设备编号
     */
    private String deviceNo;
    /**
     *挤出机状态0停机1开机2小停机
     */
    private String LineInProd;
    /**
     *时长
     */
    private Long seconds;
    /**
     *开始时间
     */

    private String startTime;
    /**
     *结束时间
     */

    private String endTime;
    /**
     *产出编号
     */
    private String productNo;



}
