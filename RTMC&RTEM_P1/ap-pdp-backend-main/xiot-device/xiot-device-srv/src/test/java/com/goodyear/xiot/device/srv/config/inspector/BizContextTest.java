package com.goodyear.xiot.device.srv.config.inspector;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BizContextTest {

    @AfterEach
    void tearDown() {
        BizContext.clear();
    }


    @Test
    void testTenantId() {
        Long tenantId = 123L;
        BizContext.setTenantId(tenantId);
        assertEquals(tenantId, BizContext.getTenantId());
        assertEquals("123", BizContext.getTenantIdAsString());
    }

    @Test
    void testUserId() {
        Long userId = 456L;
        BizContext.setUserId(userId);
        assertEquals(userId, BizContext.getUserId());
    }

    @Test
    void testRoleList() {
        List<String> roles = Arrays.asList("admin", "user");
        BizContext.setRoleList(roles);
        assertEquals(roles, BizContext.getRoleList());
    }

    @Test
    void testGroupIdList() {
        List<Long> groupIds = Arrays.asList(1L, 2L, 3L);
        BizContext.setGroupIdList(groupIds);
        assertEquals(groupIds, BizContext.getGroupIdList());
    }

    @Test
    void testClear() {
        BizContext.setUserId(123L);
        BizContext.setTenantId(456L);
        BizContext.setRoleList(Arrays.asList("admin"));
        BizContext.setGroupIdList(Arrays.asList(1L));

        assertNotNull(BizContext.getUserId());
        assertNotNull(BizContext.getTenantId());
        assertNotNull(BizContext.getRoleList());
        assertNotNull(BizContext.getGroupIdList());

        BizContext.clear();

        assertNull(BizContext.getUserId());
        assertNull(BizContext.getTenantId());
        assertNull(BizContext.getRoleList());
        assertNull(BizContext.getGroupIdList());
    }
}