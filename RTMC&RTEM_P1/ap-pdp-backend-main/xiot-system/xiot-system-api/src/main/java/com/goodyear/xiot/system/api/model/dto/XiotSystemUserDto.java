package com.goodyear.xiot.system.api.model.dto;

import lombok.Data;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;

@Data
@ToString
public class XiotSystemUserDto {

    private Long userId;
    @NotBlank
    private String username;

    private String password;
    @NotBlank
    private String mobile;

    private Long tenantId;

    private Long departmentId;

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

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    List<String> roleList;
    private List<Long> groupIdList;

    private String ip;
}
