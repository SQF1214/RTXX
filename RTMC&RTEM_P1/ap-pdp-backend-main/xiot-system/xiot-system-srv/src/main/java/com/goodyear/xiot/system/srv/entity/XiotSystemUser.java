package com.goodyear.xiot.system.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 用户信息表
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotSystemUser extends Model<XiotSystemUser> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "user_id", type = IdType.AUTO)
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private String password;

    /**
     * 手机号码
     */
    private String mobile;

    /**
     * 租户ID
     */
    private Long tenantId;

    /**
     * 部门ID
     */
    private Long departmentId;

    /**
     * 职位ID
     */
    private Long positionId;

    /**
     * 入职时间
     */
    private LocalDateTime entryTime;

    /**
     * 邮箱
     */
    private String mail;

    /**
     * 座机
     */
    private String phone;

    /**
     * 办公地点
     */
    private String location;

    /**
     * 状态 是否启用
     */
    private Boolean status;

    /**
     * 登录状态 0：未登录，1：已登录
     */
    private Boolean loginStatus;

    /**
     * 登录时间
     */
    private LocalDateTime loginTime;

    /**
     * 登出时间
     */
    private LocalDateTime logoutTime;

    /**
     * 是否接收通知 0:不接收，1：接收
     */
    private Boolean receiveNotifications;

    /**
     * 是否默认（添加租户的时候自动生成的用户为默认用户）0:不是 1:是
     */
    private Boolean isDefault;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 是否删除
     */
    @TableLogic
    private Boolean isDelete;


    @Override
    protected Serializable pkVal() {
        return this.userId;
    }

}
