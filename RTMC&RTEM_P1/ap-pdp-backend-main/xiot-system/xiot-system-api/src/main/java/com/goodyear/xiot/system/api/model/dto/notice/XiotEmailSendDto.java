package com.goodyear.xiot.system.api.model.dto.notice;

import lombok.Data;


@Data
public class XiotEmailSendDto {
    /**
     * 服务提供商
     */

    private String serviceProviderCode;

    /**
     * 邮件标题（noticeType=email时不可以为空）
     */
    private String emileTitle;

    /**
     * 通知内容
     */

    private String content;

    /**
     * 接收人（可以添加多个用","隔开）
     */

    private String recipient;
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
}
