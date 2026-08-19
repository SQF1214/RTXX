package com.goodyear.xiot.alarm.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 分析卡片配置表表
 * </p>
 * @author TT
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class AnalyzeCardConf extends Model<AnalyzeCardConf> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     *编号
     */
    @NotBlank
    private String favoriteNo;
    /**
     *英文名称
     */
    @NotBlank
    private String enName;
    /**
     *名称
     */
    @NotBlank
    private String name;

    /**
     *英文内容
     */
    @NotBlank
    private String enContent;
    /**
     *内容
     */
    @NotBlank
    private String content;

    /**
     *类型，1、通过path配置，2、通过grafana配置
     */
    @NotBlank
    private String type;
    /**
     *path路径
     */
    private String path;

    /**
     *grafana英文配置路径
     */
    private String enUrl;
    /**
     *grafana中文配置路径
     */
    private String zhUrl;
    /**
     *模块，rtmc和rtem
     */
    @NotBlank
    private String module;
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
        return this.id;
    }
    @TableField(exist = false)
    private String search;

}
