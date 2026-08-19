package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.io.Serializable;
import javax.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p>
 * 指导文件表
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class AlarmGuidanceFile extends Model<AlarmGuidanceFile> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long failureModeId;

    /**
     * 传感器类型
     */
    @NotBlank
    private String sensorType;

    /**
     * 文件名称
     */
    @NotBlank
    private String fileName;

    /**
     * 文件地址
     */
    @NotBlank
    private String fileUrl;
    /**
     * 文件类型，1产品，2故障处理，3yy管理
     */
    @NotBlank
    private String type;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;

    /**
     * 用户id
     */
    private Long userId;

    @TableField(exist = false)
    private String sapFunctionalLocation;
    @TableField(exist = false)
    private String subPartName;

    @TableField(exist = false)
    private String failureModeName;


    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
