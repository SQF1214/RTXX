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
 * 通知模板
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotNoticeTemplate extends Model<XiotNoticeTemplate> {

    private static final long serialVersionUID = 1L;


    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 模板名称
     */

    private String templateName;

    /**
     * 通知类型
     */

    private String noticeType;

    /**
     * 通知类型编码
     */

    private String noticeTypeCode;

    /**
     * 关联的通知配置名称
     */
    private String noticeConfigName;

    /**
     * 关联的通知配置id
     */
    private Long noticeConfigId;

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
     * 短信签名 （noticeType=sms时不可以为空）
     */
    private String smsSignature;

    /**
     * 接收人（可以添加多个用","隔开）
     */

    private String recipient;

    /**
     * 模板参数描述（json）
     */
    private String templateParamDescription;

    /**
     * 创建者id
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

