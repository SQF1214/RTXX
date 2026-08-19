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
 * 租户表
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotSystemTenant extends Model<XiotSystemTenant> {

    private static final long serialVersionUID = 1L;

    /**
     * 租户id
     */
    @TableId(value = "tenant_id", type = IdType.ASSIGN_ID)
    private Long tenantId;

    /**
     * 租户名称
     */
    private String tenantName;

    /**
     * 手机号码
     */
    private String tenantMobile;

    /**
     * 邮箱
     */
    private String tenantMail;

    /**
     * 秘钥
     */
    private String secret;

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
        return this.tenantId;
    }

}
