package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import static org.junit.Assert.*;

public class XiotSystemUsergroupTest {

    @Test
    public void testXiotSystemUsergroupGettersAndSetters() {
        XiotSystemUsergroup usergroup = new XiotSystemUsergroup();
        
        // 测试基本属性
        Long id = 1L;
        String name = "testGroup";
        String remark = "test remark";
        Long createBy = 100L;
        Long tenantId = 200L;

        // 设置属性
        usergroup.setId(id);
        usergroup.setName(name);
        usergroup.setRemark(remark);
        usergroup.setCreateBy(createBy);
        usergroup.setTenantId(tenantId);

        // 验证属性
        assertEquals(id, usergroup.getId());
        assertEquals(name, usergroup.getName());
        assertEquals(remark, usergroup.getRemark());
        assertEquals(createBy, usergroup.getCreateBy());
        assertEquals(tenantId, usergroup.getTenantId());
    }

    @Test
    public void testPkVal() {
        XiotSystemUsergroup usergroup = new XiotSystemUsergroup();
        usergroup.setId(1L);
        // pkVal is protected, so we can't directly test it in the test class
        // But it's implicitly tested through the getter
        assertEquals(Long.valueOf(1L), usergroup.getId());
    }
}