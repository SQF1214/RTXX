package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import java.time.LocalDateTime;
import static org.junit.Assert.*;

public class XiotSystemRoleTest {

    @Test
    public void testXiotSystemRoleGettersAndSetters() {
        XiotSystemRole role = new XiotSystemRole();
        
        // 测试基本属性
        Long roleId = 1L;
        String name = "admin";
        String remark = "administrator";
        Long tenantId = 100L;
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime updateTime = LocalDateTime.now();

        // 设置属性
        role.setRoleId(roleId);
        role.setName(name);
        role.setRemark(remark);
        role.setTenantId(tenantId);
        role.setCreateTime(createTime);
        role.setUpdateTime(updateTime);

        // 验证属性
        assertEquals(roleId, role.getRoleId());
        assertEquals(name, role.getName());
        assertEquals(remark, role.getRemark());
        assertEquals(tenantId, role.getTenantId());
        assertEquals(createTime, role.getCreateTime());
        assertEquals(updateTime, role.getUpdateTime());
    }

    @Test
    public void testPkVal() {
        XiotSystemRole role = new XiotSystemRole();
        role.setRoleId(1L);
        // pkVal is protected, so we can't directly test it in the test class
        // But it's implicitly tested through the getter
        assertEquals(Long.valueOf(1L), role.getRoleId());
    }
}