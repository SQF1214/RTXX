package com.goodyear.xiot.system.srv.web.frontend.notice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author SPF
 * @since 2021-03-30
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotNoticeSendLog extends Model<XiotNoticeSendLog> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 通知类型
     */
    private String type;

    /**
     * 收件人
     */
    private String receiver;

    /**
     * 发送内容
     */
    private String content;

    /**
     * 发送参数 邮件:主题，内容 短信:模板内容，模板参数
     */
    private String param;

    /**
     * 发送结果 成功或者失败的原因
     */
    private String result;

    /**
     * 发送时间
     */
    private LocalDateTime createTime;

    /**
     * 业务标识（某些场景中，可以根据该业务标识过去发送过的记录设置通知接收人）
     */
    private String businessKey;

    /**
     * 租户id
     */
    private Long tenantId;


    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
