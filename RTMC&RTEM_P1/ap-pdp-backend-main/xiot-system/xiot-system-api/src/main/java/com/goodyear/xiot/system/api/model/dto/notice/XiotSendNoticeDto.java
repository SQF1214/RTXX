package com.goodyear.xiot.system.api.model.dto.notice;

import lombok.Data;

@Data
public class XiotSendNoticeDto {


    /**
     *  通知模板id（不为Null时,忽略传递的noticeConfigId 获取询数据库中模板数据作为默认值）
     */
    private Long noticeTemplateId;
    /**
     * 通知配置id（noticeTemplateId为Null时,获取数据库中的）
     */
    private Long noticeConfigId;


//============模板参数================
    /**
     * 通知类型编码
     */

    private String noticeTypeCode;

    /**
     * 邮件标题（noticeType=email时不可以为空）
     */
    private String emileTitle;

    /**
     * 通知内容
     */

    private String content;

    /**
     * 短信模板编码 （noticeType=sms时不可以为空）
     */
    private String smsTemplateCode;

    /**
     * 短信模板参数（noticeType=sms时不可以为空）
     */
    private String templateParam;
    /**
     * 短信签名 （noticeType=sms时不可以为空）
     */
    private String smsSignature;

    /**
     * 接收人（可以添加多个用","隔开）
     */

    private String recipient;

//==========配置参数===============
    /**
     * 通知服务提供商代码（现版本不使用）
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

}
