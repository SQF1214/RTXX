package com.goodyear.xiot.system.srv.web.frontend.subscribe.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotSystemApp extends Model<XiotSystemApp> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    @TableField("`name`")
    private String name;

    /**
     * 备注
     */
    private String remark;

    private Long createBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /**
     * appCode
     */
    @TableField("`code`")
    private String code;

    /**
     * appKey
     */
    @TableField("`key`")
    private String key;
    /**
     * 逻辑删除标志 0：未删除   1：已删除
     */
    @TableLogic
    private Boolean isDelete;

    private Long tenant_id;


    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
