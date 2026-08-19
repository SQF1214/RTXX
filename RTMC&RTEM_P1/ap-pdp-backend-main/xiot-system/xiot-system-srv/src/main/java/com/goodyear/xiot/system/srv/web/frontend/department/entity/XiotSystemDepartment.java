package com.goodyear.xiot.system.srv.web.frontend.department.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 部门信息表 用来存放部门信息。
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotSystemDepartment extends Model<XiotSystemDepartment> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "department_id", type = IdType.AUTO)
    private Long departmentId;

    /**
     * 部门名称
     */
    private String name;

    /**
     * 部门地址
     */
    private String address;

    /**
     * 部门等级
     */
    @TableField("`level`")
    private Long level;

    /**
     * 是否启用
     */
    private int status;

    /**
     * 是否为职位
     */
    private int isPosition;

    /**
     * 父部门id
     */
    private Long parentId;

    /**
     * 职能描述
     */
    private String func;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 租户id
     */
    private Long tenant_id;


    @Override
    public Serializable pkVal() {
        return this.departmentId;
    }

}
