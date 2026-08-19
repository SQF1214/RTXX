package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.FavoriteUser;
import com.goodyear.xiot.device.srv.mapper.FavoriteUserMapper;
import com.goodyear.xiot.device.srv.service.impl.FavoriteUserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FavoriteUserServiceImplTest {

    @Mock
    private FavoriteUserMapper favoriteUserMapper;

    @InjectMocks
    private FavoriteUserServiceImpl favoriteUserService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        FavoriteUserServiceImpl service = new FavoriteUserServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        FavoriteUserServiceImpl service = new FavoriteUserServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof FavoriteUserServiceImpl);
    }
}