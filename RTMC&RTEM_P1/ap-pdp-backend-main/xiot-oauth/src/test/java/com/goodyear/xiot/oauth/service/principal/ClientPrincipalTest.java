//package com.goodyear.xiot.oauth.service.principal;
//
//import com.goodyear.xiot.oauth.service.principal.ClientPrincipal;
//import com.goodyear.xiot.oauth.domain.entity.Client;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import java.util.*;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//@SpringBootTest
//public class ClientPrincipalTest {
//
//    @Test
//    public void testClientPrincipal() {
//        // 创建Client实体
//        Client client = Client.builder()
//                .clientId("test-client")
//                .resourceIds("resource1,resource2")
//                .secretRequire(true)
//                .clientSecret("secret")
//                .scopeRequire(true)
//                .scope("read,write")
//                .authorizedGrantTypes("password,refresh_token")
//                .webServerRedirectUri("http://localhost:8080/callback")
//                .authorities("ROLE_USER,ROLE_ADMIN")
//                .accessTokenValidity(3600)
//                .refreshTokenValidity(86400)
//                .build();
//
//        ClientPrincipal clientPrincipal = new ClientPrincipal(client);
//
//        assertEquals("test-client", clientPrincipal.getClientId());
//        assertTrue(clientPrincipal.getResourceIds().contains("resource1"));
//        assertTrue(clientPrincipal.getResourceIds().contains("resource2"));
//        assertTrue(clientPrincipal.isSecretRequired());
//        assertEquals("secret", clientPrincipal.getClientSecret());
//        assertTrue(clientPrincipal.isScoped());
//        assertTrue(clientPrincipal.getScope().contains("read"));
//        assertTrue(clientPrincipal.getScope().contains("write"));
//        assertTrue(clientPrincipal.getAuthorizedGrantTypes().contains("password"));
//        assertTrue(clientPrincipal.getAuthorizedGrantTypes().contains("refresh_token"));
//        assertTrue(clientPrincipal.getRegisteredRedirectUri().contains("http://localhost:8080/callback"));
//        assertEquals(2, clientPrincipal.getAuthorities().size());
//        assertEquals(3600, clientPrincipal.getAccessTokenValiditySeconds());
//        assertEquals(86400, clientPrincipal.getRefreshTokenValiditySeconds());
//        assertFalse(clientPrincipal.isAutoApprove("read"));
//        assertNull(clientPrincipal.getAdditionalInformation());
//    }
//
//    @Test
//    public void testGettersAndSetters() {
//        Client client = new Client();
//        ClientPrincipal clientPrincipal = new ClientPrincipal(client);
//
//        clientPrincipal.setClient(client);
//        assertEquals(client, clientPrincipal.getClient());
//    }
//}