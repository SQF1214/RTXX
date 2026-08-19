package com.goodyear.xiot.system.api.model.vo;

import lombok.Data;
import lombok.ToString;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: XiotSystemDepartmentVo
 * @packageName: com.goodyear.xiot.admin.system.dto
 * @description: 部门信息VO类
 * @data: 2020/3/22 2:16 下午
 **/
@Data
@ToString
public class XiotSystemDepartmentVo {

    private Long departmentId;

    @NotBlank(message = "部门名称不允许为空")
    private String name;

    private String address;

    private Long level;

    private int status;

    private int isPosition;

    @NotNull(message = "父部门节点不允许为空")
    @Min(0)
    private Long parentId;

    private String func;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Long tenant_id;
}
