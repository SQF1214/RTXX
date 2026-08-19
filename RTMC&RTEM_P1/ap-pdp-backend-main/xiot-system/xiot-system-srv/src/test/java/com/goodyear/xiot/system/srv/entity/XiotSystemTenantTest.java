package com.goodyear.xiot.system.srv.entity;

import org.junit.Test;
import java.time.LocalDateTime;
import static org.junit.Assert.*;

public class XiotSystemTenantTest {

    @Test
    public void testXiotSystemTenantGettersAndSetters() {
        XiotSystemTenant tenant = new XiotSystemTenant();
        
        // 测试基本属性
        Long tenantId = 1L;
        String tenantName = "Test Tenant";
        String tenantMobile = "12345678901";
        String tenantMail = "tenant@example.com";
        String secret = "secret123";
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime updateTime = LocalDateTime.now();
        Boolean isDelete = false;

        // 设置属性
        tenant.setTenantId(tenantId);
        tenant.setTenantName(tenantName);
        tenant.setTenantMobile(tenantMobile);
        tenant.setTenantMail(tenantMail);
        tenant.setSecret(secret);
        tenant.setCreateTime(createTime);
        tenant.setUpdateTime(updateTime);
        tenant.setIsDelete(isDelete);

        // 验证属性
        assertEquals(tenantId, tenant.getTenantId());
        assertEquals(tenantName, tenant.getTenantName());
        assertEquals(tenantMobile, tenant.getTenantMobile());
        assertEquals(tenantMail, tenant.getTenantMail());
        assertEquals(secret, tenant.getSecret());
        assertEquals(createTime, tenant.getCreateTime());
        assertEquals(updateTime, tenant.getUpdateTime());
        assertEquals(isDelete, tenant.getIsDelete());
    }

    @Test
    public void testPkVal() {
        XiotSystemTenant tenant = new XiotSystemTenant();
        tenant.setTenantId(1L);
        assertEquals(1L, tenant.pkVal());
    }
}