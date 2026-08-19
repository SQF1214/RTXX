package com.goodyear.xiot.system.api.model.dto.notice;



import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.goodyear.xiot.base.validate.ValidateUpdate;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;


/**
 * <p>
 * 通知配置信息
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
@Data
public class XiotNoticeConfigDto {


    @NotNull(groups = ValidateUpdate.class,message = "id不可以为空")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 配置名称
     */
    @NotBlank(message = "配置名称不可以为空")
    private String configName;

    /**
     * 通知类型
     */
    @NotBlank(message = "通知类型不可以为空")
    private String noticeType;

    /**
     * 通知类型代码
     */
    @NotBlank(message = "通知类型编码不可以为空")
    private String noticeTypeCode;

    /**
     * 服务提供商
     */
    @NotBlank(message = "通知服务提供商不可以为空")
    private String serviceProvider;

    /**
     * 通知服务提供商代码
     */
    @NotBlank(message = "通知服务提供商编码不可用为空")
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
    @NotBlank(message = "密码不能为空")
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
    @NotNull(message = "创建者不可以为空")
    private Long createUser;


}
