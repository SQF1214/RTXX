package com.goodyear.xiot.system.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 班组人员对应表
 * </p>
 *
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class WorkTeamUser extends Model<WorkTeamUser> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户id
     */
    private Long userId;
    /**
     * 班组id
     */
    private Long teamId;
    /**
     * 是否为班组长，1是0否
     */
    private String isAdmin;

    /**
     * 用户名
     */
    @TableField(exist = false)
    private String userName;
    /**
     * 班组名称
     */
    @TableField(exist = false)
    private String teamName;
    /**
     * 查询条件
     */
    @TableField(exist = false)
    private String search;


    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
