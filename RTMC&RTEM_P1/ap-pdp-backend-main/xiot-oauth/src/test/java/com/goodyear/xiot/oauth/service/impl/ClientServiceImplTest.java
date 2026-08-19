//package com.goodyear.xiot.oauth.service.impl;
//
//import com.goodyear.xiot.oauth.service.impl.ClientServiceImpl;
//import com.goodyear.xiot.oauth.client.SystemClient;
//import com.goodyear.xiot.oauth.constant.MessageConstant;
//import com.goodyear.xiot.oauth.domain.entity.Client;
//import com.goodyear.xiot.oauth.service.principal.ClientPrincipal;
//import com.goodyear.xiot.system.api.model.dto.XiotSystemTenantDto;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.security.oauth2.provider.ClientDetails;
//import org.springframework.web.server.ResponseStatusException;
//
//import java.util.Arrays;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class ClientServiceImplTest {
//
//    @Test
//    public void testLoadClientByClientIdNotFound() {
//        ClientServiceImpl clientService = new ClientServiceImpl();
//
//        // Mock SystemClient
//        SystemClient systemClient = mock(SystemClient.class);
//        when(systemClient.getTenantByTenantId(anyLong())).thenReturn(null);
//
//        // 使用反射设置私有属性
//        try {
//            java.lang.reflect.Field field = ClientServiceImpl.class.getDeclaredField("systemClient");
//            field.setAccessible(true);
//            field.set(clientService, systemClient);
//        } catch (Exception e) {
//            fail("Failed to set systemClient field: " + e.getMessage());
//        }
//
//        // 测试客户端不存在的情况
//        assertThrows(ResponseStatusException.class, () -> {
//            clientService.loadClientByClientId("999");
//        });
//    }
//
//    @Test
//    public void testLoadClientByClientId() {
//        ClientServiceImpl clientService = new ClientServiceImpl();
//
//        // Mock SystemClient
//        SystemClient systemClient = mock(SystemClient.class);
//        XiotSystemTenantDto tenantDto = new XiotSystemTenantDto();
//        tenantDto.setTenantId(1L);
//        tenantDto.setSecret("secret");
//        when(systemClient.getTenantByTenantId(anyLong())).thenReturn(tenantDto);
//
//        // 使用反射设置私有属性
//        try {
//            java.lang.reflect.Field field = ClientServiceImpl.class.getDeclaredField("systemClient");
//            field.setAccessible(true);
//            field.set(clientService, systemClient);
//
//            // 设置其他必需的字段
//            java.lang.reflect.Field accessTokenValidityField = ClientServiceImpl.class.getDeclaredField("accessTokenValidity");
//            accessTokenValidityField.setAccessible(true);
//            accessTokenValidityField.set(clientService, 3600);
//
//            java.lang.reflect.Field refreshTokenValidityField = ClientServiceImpl.class.getDeclaredField("refreshTokenValidity");
//            refreshTokenValidityField.setAccessible(true);
//            refreshTokenValidityField.set(clientService, 86400);
//        } catch (Exception e) {
//            fail("Failed to set fields: " + e.getMessage());
//        }
//
//        // 测试正常情况
//        ClientDetails clientDetails = clientService.loadClientByClientId("1");
//
//        assertNotNull(clientDetails);
//        assertTrue(clientDetails instanceof ClientPrincipal);
//        assertEquals("1", clientDetails.getClientId());
//    }
//}