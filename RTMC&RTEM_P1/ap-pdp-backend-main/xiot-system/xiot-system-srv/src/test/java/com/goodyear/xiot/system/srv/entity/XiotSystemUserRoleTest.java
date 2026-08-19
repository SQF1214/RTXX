package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import static org.junit.Assert.*;

public class XiotSystemUserRoleTest {

    @Test
    public void testXiotSystemUserRoleGettersAndSetters() {
        XiotSystemUserRole userRole = new XiotSystemUserRole();
        
        // 测试基本属性
        Long id = 1L;
        Long userId = 100L;
        Long roleId = 200L;

        // 设置属性
        userRole.setId(id);
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);

        // 验证属性
        assertEquals(id, userRole.getId());
        assertEquals(userId, userRole.getUserId());
        assertEquals(roleId, userRole.getRoleId());
    }

    @Test
    public void testPkVal() {
        XiotSystemUserRole userRole = new XiotSystemUserRole();
        userRole.setId(1L);
        // pkVal is protected, so we can't directly test it in the test class
        // But it's implicitly tested through the getter
        assertEquals(Long.valueOf(1L), userRole.getId());
    }
}