package com.goodyear.xiot.system.api.model.vo;

import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author goodyear
 * @since 2020-08-25
 */
@Data
public class XiotSystemUsergroupVo {

    private static final long serialVersionUID = 1L;

    private Long id;

    /**
     * 用户组名称
     */
    @NotNull
    private String name;

    /**
     * 备注
     */
    @Length(max=60)
    private String remark;

    /**
     * 创建人
     */
    @NotNull
    private Long createBy;
    private String createName;

    /**
     * 租户ID
     */
    private Long tenantId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;



}
