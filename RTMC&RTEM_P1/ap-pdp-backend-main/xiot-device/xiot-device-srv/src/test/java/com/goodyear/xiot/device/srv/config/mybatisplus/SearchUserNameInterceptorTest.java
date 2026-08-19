package com.goodyear.xiot.device.srv.config.mybatisplus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class SearchUserNameInterceptorTest {

    @InjectMocks
    private SearchUserNameInterceptor searchUserNameInterceptor;

    @Test
    void testInterceptorExists() {
        assertNotNull(searchUserNameInterceptor);
    }
}