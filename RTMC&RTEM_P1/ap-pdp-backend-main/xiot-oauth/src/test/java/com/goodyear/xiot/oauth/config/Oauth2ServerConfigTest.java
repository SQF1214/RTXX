//package com.goodyear.xiot.oauth.config;
//
//import com.goodyear.xiot.oauth.config.Oauth2ServerConfig;
//import com.goodyear.xiot.oauth.client.SystemClient;
//import com.goodyear.xiot.oauth.component.JwtTokenEnhancer;
//import com.goodyear.xiot.oauth.service.ClientService;
//import com.goodyear.xiot.oauth.service.UserService;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.oauth2.provider.token.store.JwtAccessTokenConverter;
//
//import java.security.KeyPair;
//import java.security.KeyPairGenerator;
//import java.security.NoSuchAlgorithmException;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class Oauth2ServerConfigTest {
//
//    @Test
//    public void testAccessTokenConverter() throws NoSuchAlgorithmException {
//        // 创建所需的依赖
//        UserService userService = mock(UserService.class);
//        ClientService clientService = mock(ClientService.class);
//        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
//        JwtTokenEnhancer jwtTokenEnhancer = mock(JwtTokenEnhancer.class);
//        SystemClient systemClient = mock(SystemClient.class);
//
//        Oauth2ServerConfig config = new Oauth2ServerConfig(userService, clientService,
//                authenticationManager, jwtTokenEnhancer, systemClient);
//
//        JwtAccessTokenConverter converter = config.accessTokenConverter();
//
//        assertNotNull(converter);
//    }
//
//    @Test
//    public void testKeyPair() throws NoSuchAlgorithmException {
//        // 创建所需的依赖
//        UserService userService = mock(UserService.class);
//        ClientService clientService = mock(ClientService.class);
//        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
//        JwtTokenEnhancer jwtTokenEnhancer = mock(JwtTokenEnhancer.class);
//        SystemClient systemClient = mock(SystemClient.class);
//
//        Oauth2ServerConfig config = new Oauth2ServerConfig(userService, clientService,
//                authenticationManager, jwtTokenEnhancer, systemClient);
//
//        KeyPair keyPair = config.keyPair();
//
//        assertNotNull(keyPair);
//        assertNotNull(keyPair.getPublic());
//        assertNotNull(keyPair.getPrivate());
//    }
//}