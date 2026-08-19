//package com.goodyear.xiot.oauth.domain.entity;
//
//import com.goodyear.xiot.oauth.domain.entity.User;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import java.util.Arrays;
//import java.util.List;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//@SpringBootTest
//public class UserTest {
//
//    @Test
//    public void testNoArgsConstructor() {
//        User user = new User();
//        assertNotNull(user);
//    }
//
//    @Test
//    public void testAllArgsConstructor() {
//        Long userId = 1L;
//        String userName = "testuser";
//        String password = "password";
//        Boolean status = true;
//        Long tenantId = 100L;
//        List<String> roleList = Arrays.asList("ROLE_USER", "ROLE_ADMIN");
//        List<Long> groupIdList = Arrays.asList(1L, 2L);
//
//        User user = new User(userId, userName, password, status, tenantId, roleList, groupIdList);
//
//        assertEquals(userId, user.getUserId());
//        assertEquals(userName, user.getUserName());
//        assertEquals(password, user.getPassword());
//        assertEquals(status, user.getStatus());
//        assertEquals(tenantId, user.getTenantId());
//        assertEquals(roleList, user.getRoleList());
//        assertEquals(groupIdList, user.getGroupIdList());
//    }
//
//    @Test
//    public void testBuilder() {
//        Long userId = 1L;
//        String userName = "testuser";
//        String password = "password";
//        Boolean status = true;
//        Long tenantId = 100L;
//        List<String> roleList = Arrays.asList("ROLE_USER", "ROLE_ADMIN");
//        List<Long> groupIdList = Arrays.asList(1L, 2L);
//
//        User user = User.builder()
//                .userId(userId)
//                .userName(userName)
//                .password(password)
//                .status(status)
//                .tenantId(tenantId)
//                .roleList(roleList)
//                .groupIdList(groupIdList)
//                .build();
//
//        assertEquals(userId, user.getUserId());
//        assertEquals(userName, user.getUserName());
//        assertEquals(password, user.getPassword());
//        assertEquals(status, user.getStatus());
//        assertEquals(tenantId, user.getTenantId());
//        assertEquals(roleList, user.getRoleList());
//        assertEquals(groupIdList, user.getGroupIdList());
//    }
//
//    @Test
//    public void testGettersAndSetters() {
//        User user = new User();
//
//        Long userId = 1L;
//        String userName = "testuser";
//        String password = "password";
//        Boolean status = true;
//        Long tenantId = 100L;
//        List<String> roleList = Arrays.asList("ROLE_USER", "ROLE_ADMIN");
//        List<Long> groupIdList = Arrays.asList(1L, 2L);
//
//        user.setUserId(userId);
//        user.setUserName(userName);
//        user.setPassword(password);
//        user.setStatus(status);
//        user.setTenantId(tenantId);
//        user.setRoleList(roleList);
//        user.setGroupIdList(groupIdList);
//
//        assertEquals(userId, user.getUserId());
//        assertEquals(userName, user.getUserName());
//        assertEquals(password, user.getPassword());
//        assertEquals(status, user.getStatus());
//        assertEquals(tenantId, user.getTenantId());
//        assertEquals(roleList, user.getRoleList());
//        assertEquals(groupIdList, user.getGroupIdList());
//    }
//}