//package com.goodyear.xiot.oauth.custom;
//
//import com.goodyear.xiot.oauth.custom.CustomProvider;
//import com.goodyear.xiot.oauth.service.UserService;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class CustomProviderTest {
//
//    @Test
//    public void testSupports() {
//        UserService userService = mock(UserService.class);
//        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
//
//        CustomProvider provider = new CustomProvider(userService, passwordEncoder);
//
//        assertTrue(provider.supports(UsernamePasswordAuthenticationToken.class));
//    }
//
//    @Test
//    public void testGetUserDetailsService() {
//        UserService userService = mock(UserService.class);
//        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
//
//        CustomProvider provider = new CustomProvider(userService, passwordEncoder);
//
//        assertEquals(userService, provider.getUserDetailsService());
//    }
//
//    @Test
//    public void testGetPasswordEndcoder() {
//        UserService userService = mock(UserService.class);
//        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
//
//        CustomProvider provider = new CustomProvider(userService, passwordEncoder);
//
//        assertEquals(passwordEncoder, provider.getPasswordEncoder());
//    }
//}