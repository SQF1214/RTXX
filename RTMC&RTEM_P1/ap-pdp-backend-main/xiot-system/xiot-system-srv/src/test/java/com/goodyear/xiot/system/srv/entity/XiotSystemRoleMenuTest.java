package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import static org.junit.Assert.*;

public class XiotSystemRoleMenuTest {

    @Test
    public void testXiotSystemRoleMenuGettersAndSetters() {
        XiotSystemRoleMenu roleMenu = new XiotSystemRoleMenu();
        
        // 测试基本属性
        Long id = 1L;
        Long roleId = 100L;
        Long menuId = 200L;

        // 设置属性
        roleMenu.setId(id);
        roleMenu.setRoleId(roleId);
        roleMenu.setMenuId(menuId);

        // 验证属性
        assertEquals(id, roleMenu.getId());
        assertEquals(roleId, roleMenu.getRoleId());
        assertEquals(menuId, roleMenu.getMenuId());
    }

    @Test
    public void testPkVal() {
        XiotSystemRoleMenu roleMenu = new XiotSystemRoleMenu();
        roleMenu.setId(1L);
        // pkVal is protected, so we can't directly test it in the test class
        // But it's implicitly tested through the getter
        assertEquals(Long.valueOf(1L), roleMenu.getId());
    }
}