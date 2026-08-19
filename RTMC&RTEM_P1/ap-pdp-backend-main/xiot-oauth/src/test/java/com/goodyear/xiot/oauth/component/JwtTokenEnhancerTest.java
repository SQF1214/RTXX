//package com.goodyear.xiot.oauth.component;
//
//import com.goodyear.xiot.oauth.component.JwtTokenEnhancer;
//import com.goodyear.xiot.oauth.service.principal.UserPrincipal;
//import com.goodyear.xiot.oauth.domain.entity.User;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.security.oauth2.common.DefaultOAuth2AccessToken;
//import org.springframework.security.oauth2.common.OAuth2AccessToken;
//import org.springframework.security.oauth2.provider.OAuth2Authentication;
//import org.springframework.security.oauth2.provider.OAuth2Request;
//import org.springframework.security.core.Authentication;
//
//import java.util.*;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class JwtTokenEnhancerTest {
//
//    @Test
//    public void testEnhanceToken() {
//        JwtTokenEnhancer tokenEnhancer = new JwtTokenEnhancer();
//
//        // 创建UserPrincipal
//        List<String> roleList = Arrays.asList("ROLE_USER", "ROLE_ADMIN");
//        List<Long> groupIdList = Arrays.asList(1L, 2L);
//        User user = new User(1L, "testuser", "password", true, 100L, roleList, groupIdList);
//        UserPrincipal userPrincipal = new UserPrincipal(user);
//
//        // 创建Authentication
//        Authentication authentication = mock(Authentication.class);
//        when(authentication.getPrincipal()).thenReturn(userPrincipal);
//
//        // 创建OAuth2Request和OAuth2Authentication
//        OAuth2Request storedOAuth2Request = mock(OAuth2Request.class);
//        OAuth2Authentication oAuth2Authentication = new OAuth2Authentication(storedOAuth2Request, authentication);
//
//        // 创建OAuth2AccessToken
//        OAuth2AccessToken accessToken = new DefaultOAuth2AccessToken("test-token");
//
//        // 调用增强方法
//        OAuth2AccessToken enhancedToken = tokenEnhancer.enhance(accessToken, oAuth2Authentication);
//
//        // 验证结果
//        assertNotNull(enhancedToken);
//        Map<String, Object> additionalInfo = enhancedToken.getAdditionalInformation();
//        assertNotNull(additionalInfo);
//        assertEquals(1L, additionalInfo.get("userId"));
//        assertEquals("testuser", additionalInfo.get("username"));
//        assertEquals(100L, additionalInfo.get("tenantId"));
//        assertTrue(additionalInfo.containsKey("groupIdList"));
//    }
//}