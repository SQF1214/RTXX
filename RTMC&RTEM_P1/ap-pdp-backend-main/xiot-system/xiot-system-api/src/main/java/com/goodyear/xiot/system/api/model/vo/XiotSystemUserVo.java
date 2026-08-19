package com.goodyear.xiot.system.api.model.vo;

import lombok.Data;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: XiotAdminUserVo
 * @packageName: com.goodyear.xiot.admin.system.dto
 * @description: 管理员用户Vo
 * @data: 2020/3/22 8:45 上午
 **/
@Data
@ToString
public class XiotSystemUserVo {

    private Long userId;
    @NotBlank
    private String username;

    private String password;
//    @NotBlank
    private String mobile;

    private Long tenantId;

    private XiotSystemDepartmentVo departmentVo;

    private Long positionId;

    private LocalDateTime entryTime;

    private String mail;

    private String phone;

    private String location;

    private Boolean status;

    /**
     * 登录状态 0：未登录，1：已登录
     */
    private Boolean loginStatus;

    /**
     * 登录时间
     */
    private LocalDateTime loginTime;

    /**
     * 登出时间
     */
    private LocalDateTime logoutTime;

    /**
     * 是否接收通知 0:不接收，1：接收
     */
    private Boolean receiveNotifications;
    
    /**
     * 是否默认（添加租户的时候自动生成的用户为默认用户）0:不是 1:是
     */
    private Boolean isDefault;

    private String deptName;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    List<XiotSystemRoleVo> roleList;

    private String roleNames;

    private String ip;
    private List<String> permissions;
}
