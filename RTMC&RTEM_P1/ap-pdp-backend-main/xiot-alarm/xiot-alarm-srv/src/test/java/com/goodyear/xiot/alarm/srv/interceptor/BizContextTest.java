package com.goodyear.xiot.alarm.srv.interceptor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BizContextTest {

    @BeforeEach
    void setUp() {
        BizContext.clear();
    }

    @AfterEach
    void tearDown() {
        BizContext.clear();
    }

    @Test
    void testSetAndGetUserId() {
        Long userId = 123L;
        BizContext.setUserId(userId);
        assertEquals(userId, BizContext.getUserId());
    }

    @Test
    void testSetAndGetTenantId() {
        Long tenantId = 456L;
        BizContext.setTenantId(tenantId);
        assertEquals(tenantId, BizContext.getTenantId());
    }

    @Test
    void testSetAndGetRoleList() {
        List<String> roleList = new ArrayList<>();
        roleList.add("ROLE_ADMIN");
        roleList.add("ROLE_USER");
        
        BizContext.setRoleList(roleList);
        List<String> retrievedRoleList = BizContext.getRoleList();
        
        assertNotNull(retrievedRoleList);
        assertEquals(2, retrievedRoleList.size());
        assertEquals("ROLE_ADMIN", retrievedRoleList.get(0));
        assertEquals("ROLE_USER", retrievedRoleList.get(1));
    }

    @Test
    void testSetAndGetGroupIdList() {
        List<Long> groupIdList = new ArrayList<>();
        groupIdList.add(1L);
        groupIdList.add(2L);
        groupIdList.add(3L);
        
        BizContext.setGroupIdList(groupIdList);
        List<Long> retrievedGroupIdList = BizContext.getGroupIdList();
        
        assertNotNull(retrievedGroupIdList);
        assertEquals(3, retrievedGroupIdList.size());
        assertEquals(1L, retrievedGroupIdList.get(0));
        assertEquals(2L, retrievedGroupIdList.get(1));
        assertEquals(3L, retrievedGroupIdList.get(2));
    }

    @Test
    void testClear() {
        // 设置所有值
        BizContext.setUserId(123L);
        BizContext.setTenantId(456L);
        BizContext.setRoleList(new ArrayList<>());
        BizContext.setGroupIdList(new ArrayList<>());
        
        // 确保值已设置
        assertNotNull(BizContext.getUserId());
        assertNotNull(BizContext.getTenantId());
        assertNotNull(BizContext.getRoleList());
        assertNotNull(BizContext.getGroupIdList());
        
        // 清除所有值
        BizContext.clear();
        
        // 验证所有值都被清除
        assertNull(BizContext.getUserId());
        assertNull(BizContext.getTenantId());
        assertNull(BizContext.getRoleList());
        assertNull(BizContext.getGroupIdList());
    }

    @Test
    void testGetUnsetValues() {
        // 验证未设置的值返回null
        assertNull(BizContext.getUserId());
        assertNull(BizContext.getTenantId());
        assertNull(BizContext.getRoleList());
        assertNull(BizContext.getGroupIdList());
    }
}