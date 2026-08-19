package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import static org.junit.Assert.*;

public class UserAlertPermissionTest {

    @Test
    public void testUserAlertPermissionGettersAndSetters() {
        UserAlertPermission userAlertPermission = new UserAlertPermission();
        
        // 测试基本属性
        Long id = 1L;
        Long userId = 100L;
        Integer isAlert = 1;

        // 设置属性
        userAlertPermission.setId(id);
        userAlertPermission.setUserId(userId);
        userAlertPermission.setIsAlert(isAlert);

        // 验证属性
        assertEquals(id, userAlertPermission.getId());
        assertEquals(userId, userAlertPermission.getUserId());
        assertEquals(isAlert, userAlertPermission.getIsAlert());
    }

    @Test
    public void testPkVal() {
        UserAlertPermission userAlertPermission = new UserAlertPermission();
        userAlertPermission.setId(1L);
        assertEquals(1L, userAlertPermission.pkVal());
    }
}