package com.goodyear.xiot.system.api.model.dto.notice;

import lombok.Data;


@Data
public class XiotSmsSendDto {
    /**
     * 服务提供商
     */

    private String serviceProviderCode;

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
     * 短信签名 （noticeType=sms时不可以为空）
     */
    private String smsSignature;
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
     * 接收人（可以添加多个用","隔开）
     */

    private String recipient;


}
