package com.goodyear.xiot.system.api.model.dto.notice;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.goodyear.xiot.base.validate.ValidateUpdate;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;


/**
 * <p>
 * 通知模板
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
@Data
public class XiotNoticeTemplateDto {

    private static final long serialVersionUID = 1L;

    @NotNull(groups = ValidateUpdate.class,message = "id不可以为空")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 模板名称
     */
    @NotBlank(message = "模板名称不能为空")
    private String templateName;

    /**
     * 通知类型
     */
    @NotBlank(message = "通知类型不能为空")
    private String noticeType;

    /**
     * 通知类型编码
     */
    @NotBlank(message = "通知类型编码不能为空")
    private String noticeTypeCode;

    /**
     * 关联的通知配置名称
     */
    @NotBlank(message = "关联的通知配置名称不能为空")
    private String noticeConfigName;

    /**
     * 关联的通知配置id
     */
    @NotNull(message = "关联的通知配置id不能为空")
    private Long noticeConfigId;

    /**
     * 邮件标题（noticeType=email时不可以为空）     */
    private String emileTitle;

    /**
     * 通知内容
     */
    @NotBlank(message = "通知内容不能为空")
    //@Length(max = 500,message = "长度不能超过500个字")
    private String content;

    /**
     * 短信模板编码 （noticeType=sms时不可以为空）
     */
    private String smsTemplateCode;

    /**
     * 短信签名 （noticeType=sms时不可以为空）
     */
    private String smsSignature;

    /**
     * 模板参数描述（json）
     */
   private String templateParamDescription;

    /**
     * 接收人（可以添加多个用","隔开）
     */
    @NotBlank(message = "接收人不能为空")
    private String recipient;

    /**
     * 创建者id
     */
    @NotNull(message = "创建者不能为空")
    private Long createUser;

}

