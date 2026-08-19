//package com.goodyear.xiot.oauth.domain.entity;
//
//import com.goodyear.xiot.oauth.domain.entity.Client;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//@SpringBootTest
//public class ClientTest {
//
//    @Test
//    public void testNoArgsConstructor() {
//        Client client = new Client();
//        assertNotNull(client);
//    }
//
//    @Test
//    public void testAllArgsConstructor() {
//        String clientId = "test-client";
//        String resourceIds = "resource1,resource2";
//        Boolean secretRequire = true;
//        String clientSecret = "secret";
//        Boolean scopeRequire = true;
//        String scope = "read,write";
//        String authorizedGrantTypes = "password,refresh_token";
//        String webServerRedirectUri = "http://localhost:8080/callback";
//        String authorities = "ROLE_USER,ROLE_ADMIN";
//        Integer accessTokenValidity = 3600;
//        Integer refreshTokenValidity = 86400;
//
//        Client client = new Client(clientId, resourceIds, secretRequire, clientSecret,
//                scopeRequire, scope, authorizedGrantTypes, webServerRedirectUri,
//                authorities, accessTokenValidity, refreshTokenValidity);
//
//        assertEquals(clientId, client.getClientId());
//        assertEquals(resourceIds, client.getResourceIds());
//        assertEquals(secretRequire, client.getSecretRequire());
//        assertEquals(clientSecret, client.getClientSecret());
//        assertEquals(scopeRequire, client.getScopeRequire());
//        assertEquals(scope, client.getScope());
//        assertEquals(authorizedGrantTypes, client.getAuthorizedGrantTypes());
//        assertEquals(webServerRedirectUri, client.getWebServerRedirectUri());
//        assertEquals(authorities, client.getAuthorities());
//        assertEquals(accessTokenValidity, client.getAccessTokenValidity());
//        assertEquals(refreshTokenValidity, client.getRefreshTokenValidity());
//    }
//
//    @Test
//    public void testBuilder() {
//        String clientId = "test-client";
//        String resourceIds = "resource1,resource2";
//        Boolean secretRequire = true;
//        String clientSecret = "secret";
//        Boolean scopeRequire = true;
//        String scope = "read,write";
//        String authorizedGrantTypes = "password,refresh_token";
//        String webServerRedirectUri = "http://localhost:8080/callback";
//        String authorities = "ROLE_USER,ROLE_ADMIN";
//        Integer accessTokenValidity = 3600;
//        Integer refreshTokenValidity = 86400;
//
//        Client client = Client.builder()
//                .clientId(clientId)
//                .resourceIds(resourceIds)
//                .secretRequire(secretRequire)
//                .clientSecret(clientSecret)
//                .scopeRequire(scopeRequire)
//                .scope(scope)
//                .authorizedGrantTypes(authorizedGrantTypes)
//                .webServerRedirectUri(webServerRedirectUri)
//                .authorities(authorities)
//                .accessTokenValidity(accessTokenValidity)
//                .refreshTokenValidity(refreshTokenValidity)
//                .build();
//
//        assertEquals(clientId, client.getClientId());
//        assertEquals(resourceIds, client.getResourceIds());
//        assertEquals(secretRequire, client.getSecretRequire());
//        assertEquals(clientSecret, client.getClientSecret());
//        assertEquals(scopeRequire, client.getScopeRequire());
//        assertEquals(scope, client.getScope());
//        assertEquals(authorizedGrantTypes, client.getAuthorizedGrantTypes());
//        assertEquals(webServerRedirectUri, client.getWebServerRedirectUri());
//        assertEquals(authorities, client.getAuthorities());
//        assertEquals(accessTokenValidity, client.getAccessTokenValidity());
//        assertEquals(refreshTokenValidity, client.getRefreshTokenValidity());
//    }
//
//    @Test
//    public void testGettersAndSetters() {
//        Client client = new Client();
//
//        String clientId = "test-client";
//        String resourceIds = "resource1,resource2";
//        Boolean secretRequire = true;
//        String clientSecret = "secret";
//        Boolean scopeRequire = true;
//        String scope = "read,write";
//        String authorizedGrantTypes = "password,refresh_token";
//        String webServerRedirectUri = "http://localhost:8080/callback";
//        String authorities = "ROLE_USER,ROLE_ADMIN";
//        Integer accessTokenValidity = 3600;
//        Integer refreshTokenValidity = 86400;
//
//        client.setClientId(clientId);
//        client.setResourceIds(resourceIds);
//        client.setSecretRequire(secretRequire);
//        client.setClientSecret(clientSecret);
//        client.setScopeRequire(scopeRequire);
//        client.setScope(scope);
//        client.setAuthorizedGrantTypes(authorizedGrantTypes);
//        client.setWebServerRedirectUri(webServerRedirectUri);
//        client.setAuthorities(authorities);
//        client.setAccessTokenValidity(accessTokenValidity);
//        client.setRefreshTokenValidity(refreshTokenValidity);
//
//        assertEquals(clientId, client.getClientId());
//        assertEquals(resourceIds, client.getResourceIds());
//        assertEquals(secretRequire, client.getSecretRequire());
//        assertEquals(clientSecret, client.getClientSecret());
//        assertEquals(scopeRequire, client.getScopeRequire());
//        assertEquals(scope, client.getScope());
//        assertEquals(authorizedGrantTypes, client.getAuthorizedGrantTypes());
//        assertEquals(webServerRedirectUri, client.getWebServerRedirectUri());
//        assertEquals(authorities, client.getAuthorities());
//        assertEquals(accessTokenValidity, client.getAccessTokenValidity());
//        assertEquals(refreshTokenValidity, client.getRefreshTokenValidity());
//    }
//}