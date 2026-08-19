//package com.goodyear.xiot.oauth.service.impl;
//
//import com.goodyear.xiot.oauth.service.impl.UserServiceImpl;
//import com.goodyear.xiot.oauth.client.SystemClient;
//import com.goodyear.xiot.oauth.constant.MessageConstant;
//import com.goodyear.xiot.oauth.service.principal.UserPrincipal;
//import com.goodyear.xiot.system.api.model.dto.XiotSystemUserDto;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.security.core.userdetails.UserDetails;
//import org.springframework.security.core.userdetails.UsernameNotFoundException;
//
//import java.util.Arrays;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class UserServiceImplTest {
//
//    @Test
//    public void testLoadUserByUsernameNotFound() {
//        UserServiceImpl userService = new UserServiceImpl();
//
//        // Mock SystemClient
//        SystemClient systemClient = mock(SystemClient.class);
//        when(systemClient.getUserByUsername(anyString())).thenReturn(null);
//
//        // 使用反射设置私有属性
//        try {
//            java.lang.reflect.Field field = UserServiceImpl.class.getDeclaredField("systemClient");
//            field.setAccessible(true);
//            field.set(userService, systemClient);
//        } catch (Exception e) {
//            fail("Failed to set systemClient field: " + e.getMessage());
//        }
//
//        // 测试用户不存在的情况
//        assertThrows(UsernameNotFoundException.class, () -> {
//            userService.loadUserByUsername("nonexistent");
//        });
//    }
//
//    @Test
//    public void testLoadUserByUsername() {
//        UserServiceImpl userService = new UserServiceImpl();
//
//        // Mock SystemClient
//        SystemClient systemClient = mock(SystemClient.class);
//        XiotSystemUserDto userDto = new XiotSystemUserDto();
//        userDto.setUserId(1L);
//        userDto.setUsername("testuser");
//        userDto.setPassword("password");
//        userDto.setStatus(true);
//        userDto.setTenantId(100L);
//        userDto.setRoleList(Arrays.asList("ROLE_USER"));
//        userDto.setGroupIdList(Arrays.asList(1L, 2L));
//        when(systemClient.getUserByUsername(anyString())).thenReturn(userDto);
//
//        // 使用反射设置私有属性
//        try {
//            java.lang.reflect.Field field = UserServiceImpl.class.getDeclaredField("systemClient");
//            field.setAccessible(true);
//            field.set(userService, systemClient);
//        } catch (Exception e) {
//            fail("Failed to set systemClient field: " + e.getMessage());
//        }
//
//        // 测试正常情况
//        UserDetails userDetails = userService.loadUserByUsername("testuser");
//
//        assertNotNull(userDetails);
//        assertTrue(userDetails instanceof UserPrincipal);
//        assertEquals("testuser", userDetails.getUsername());
//    }
//}