package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import java.time.LocalDateTime;
import static org.junit.Assert.*;

public class XiotSystemUserTest {

    @Test
    public void testXiotSystemUserGettersAndSetters() {
        XiotSystemUser user = new XiotSystemUser();
        
        // 测试基本属性
        Long userId = 1L;
        String username = "testuser";
        String password = "password";
        String mobile = "12345678901";
        Long tenantId = 100L;
        Long departmentId = 200L;
        Long positionId = 300L;
        LocalDateTime entryTime = LocalDateTime.now();
        String mail = "test@example.com";
        String phone = "010-12345678";
        String location = "Beijing";
        Boolean status = true;
        Boolean loginStatus = false;
        LocalDateTime loginTime = LocalDateTime.now();
        LocalDateTime logoutTime = LocalDateTime.now();
        Boolean receiveNotifications = true;
        Boolean isDefault = false;
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime updateTime = LocalDateTime.now();
        Boolean isDelete = false;

        // 设置属性
        user.setUserId(userId);
        user.setUsername(username);
        user.setPassword(password);
        user.setMobile(mobile);
        user.setTenantId(tenantId);
        user.setDepartmentId(departmentId);
        user.setPositionId(positionId);
        user.setEntryTime(entryTime);
        user.setMail(mail);
        user.setPhone(phone);
        user.setLocation(location);
        user.setStatus(status);
        user.setLoginStatus(loginStatus);
        user.setLoginTime(loginTime);
        user.setLogoutTime(logoutTime);
        user.setReceiveNotifications(receiveNotifications);
        user.setIsDefault(isDefault);
        user.setCreateTime(createTime);
        user.setUpdateTime(updateTime);
        user.setIsDelete(isDelete);

        // 验证属性
        assertEquals(userId, user.getUserId());
        assertEquals(username, user.getUsername());
        assertEquals(password, user.getPassword());
        assertEquals(mobile, user.getMobile());
        assertEquals(tenantId, user.getTenantId());
        assertEquals(departmentId, user.getDepartmentId());
        assertEquals(positionId, user.getPositionId());
        assertEquals(entryTime, user.getEntryTime());
        assertEquals(mail, user.getMail());
        assertEquals(phone, user.getPhone());
        assertEquals(location, user.getLocation());
        assertEquals(status, user.getStatus());
        assertEquals(loginStatus, user.getLoginStatus());
        assertEquals(loginTime, user.getLoginTime());
        assertEquals(logoutTime, user.getLogoutTime());
        assertEquals(receiveNotifications, user.getReceiveNotifications());
        assertEquals(isDefault, user.getIsDefault());
        assertEquals(createTime, user.getCreateTime());
        assertEquals(updateTime, user.getUpdateTime());
        assertEquals(isDelete, user.getIsDelete());
    }

    @Test
    public void testPkVal() {
        XiotSystemUser user = new XiotSystemUser();
        user.setUserId(1L);
        assertEquals(1L, user.pkVal());
    }
}