package com.goodyear.xiot.gateway.filter;

import com.goodyear.xiot.gateway.config.IgnoreUrlsConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import java.net.URI;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthGlobalFilterTest {

    private AuthGlobalFilter authGlobalFilter;

    @Mock
    private IgnoreUrlsConfig ignoreUrlsConfig;

    @Mock
    private ServerWebExchange exchange;

    @Mock
    private WebFilterChain chain;

    @Mock
    private ServerHttpRequest request;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        authGlobalFilter = new AuthGlobalFilter();
        
        // 使用反射设置私有字段
        try {
            java.lang.reflect.Field field = AuthGlobalFilter.class.getDeclaredField("ignoreUrlsConfig");
            field.setAccessible(true);
            field.set(authGlobalFilter, ignoreUrlsConfig);
        } catch (Exception e) {
            fail("Failed to set ignoreUrlsConfig field: " + e.getMessage());
        }
    }

    @Test
    void testConstructor() {
        assertNotNull(authGlobalFilter);
    }

    @Test
    void testGetOrder() {
        assertEquals(2, authGlobalFilter.getOrder());
    }
}