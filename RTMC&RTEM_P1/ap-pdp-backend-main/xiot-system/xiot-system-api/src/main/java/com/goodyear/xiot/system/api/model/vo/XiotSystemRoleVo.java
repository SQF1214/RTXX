package com.goodyear.xiot.system.api.model.vo;

import lombok.Data;
import lombok.ToString;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: XiotAdminRoleVo
 * @packageName: com.goodyear.xiot.admin.system.dto
 * @description: 角色VO类
 * @data: 2020/3/22 12:21 下午
 **/
@Data
@ToString
public class XiotSystemRoleVo {

    private Long roleId;

    @NotBlank(message = "角色名称不得为空")
    private String name;

    @Length(max=60)
    private String remark;

    /**
     * 租户ID
     */
    private Long tenantId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
    @NotNull
    @Size(min = 1,message = "角色不能没有菜单信息")
    List<XiotSystemMenuVo> menuInfos;
}
