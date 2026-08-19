package com.goodyear.xiot.system.srv.web.frontend.notice.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;


/**
 * <p>
 * 通知配置信息
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotNoticeConfig extends Model<XiotNoticeConfig> {

    private static final long serialVersionUID = 1L;


    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 配置名称
     */

    private String configName;

    /**
     * 通知类型
     */

    private String noticeType;

    /**
     * 通知类型代码
     */

    private String noticeTypeCode;

    /**
     * 服务提供商
     */

    private String serviceProvider;

    /**
     * 通知服务提供商代码
     */

    private String serviceProviderCode;

    /**
     * 邮箱服务器地址（noticeType=email时不可以为空）
     */
    private String serverAddress;

    /**
     * 邮箱服务器端口（noticeType=email时不可以为空）
     */
    private Integer port;

    /**
     * 邮件发送人（noticeType=email时不可以为空）
     */
    private String sender;

    /**
     * 邮件用户名（noticeType=email时不可以为空）
     */
    private String username;

    /**
     * 密码
     */

    private String password;

    /**
     * API支持的RegionID，如短信API的值为：cn-hangzhou（noticeType=sms时不可以为空）
     */
    private String regionId;

    /**
     * 访问密钥 ID。AccessKey 用于调用 API。（noticeType=sms时不可以为空）
     */
    private String accesskeyId;

    /**
     * 所属用户id
     */

    private Long createUser;

    @TableLogic
    private Integer deleted;

    /**
     * 租户id
     */
    private Long tenantId;

    @Override
    public Serializable pkVal() {
        return this.id;
    }

}
