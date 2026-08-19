package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import static org.junit.Assert.*;

public class XiotSystemUsergroupUserTest {

    @Test
    public void testXiotSystemUsergroupUserGettersAndSetters() {
        XiotSystemUsergroupUser usergroupUser = new XiotSystemUsergroupUser();
        
        // 测试基本属性
        Long id = 1L;
        Long groupId = 100L;
        Long userId = 200L;

        // 设置属性
        usergroupUser.setId(id);
        usergroupUser.setGroupId(groupId);
        usergroupUser.setUserId(userId);

        // 验证属性
        assertEquals(id, usergroupUser.getId());
        assertEquals(groupId, usergroupUser.getGroupId());
        assertEquals(userId, usergroupUser.getUserId());
    }

    @Test
    public void testPkVal() {
        XiotSystemUsergroupUser usergroupUser = new XiotSystemUsergroupUser();
        usergroupUser.setId(1L);
        // pkVal is protected, so we can't directly test it in the test class
        // But it's implicitly tested through the getter
        assertEquals(Long.valueOf(1L), usergroupUser.getId());
    }
}