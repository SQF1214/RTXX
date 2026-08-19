package com.goodyear.xiot.system.api.model.vo;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.goodyear.xiot.system.api.model.serializer.LongJsonDeserializer;
import com.goodyear.xiot.system.api.model.serializer.LongJsonSerializer;
import com.goodyear.xiot.system.api.model.serializer.LongJsonDeserializer;
import com.goodyear.xiot.system.api.model.serializer.LongJsonSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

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
public class XiotSystemTenantVo {

    /**
     * 租户id
     */
    @JsonSerialize(using = LongJsonSerializer.class)
    @JsonDeserialize(using = LongJsonDeserializer.class)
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
     * 默认管理员ID
     */
    private Long userId;

    /**
     * 默认管理员名称
     */
    private String userName;

}
