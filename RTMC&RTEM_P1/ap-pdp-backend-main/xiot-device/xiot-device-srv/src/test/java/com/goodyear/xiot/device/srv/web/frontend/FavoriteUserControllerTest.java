package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.FavoriteUser;
import com.goodyear.xiot.device.srv.mapper.FavoriteUserMapper;
import com.goodyear.xiot.device.srv.service.FavoriteUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FavoriteUserControllerTest {

    @Mock
    private FavoriteUserMapper favoriteUserMapper;

    @Mock
    private FavoriteUserService favoriteUserService;

    @InjectMocks
    private FavoriteUserController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetList() {
        // Given
        String isFavorite = "1";
        List<FavoriteUser> favoriteUsers = new ArrayList<>();
        FavoriteUser user = new FavoriteUser();
        user.setIsFavorite(isFavorite);
        favoriteUsers.add(user);
        when(favoriteUserMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(favoriteUsers);

        // When
        R result = controller.getList(isFavorite);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertFalse(((List<?>) result.getData()).isEmpty());
        verify(favoriteUserMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
    }

    @Test
    void testGetAll() {
        // Given
        FavoriteUser favoriteUser = new FavoriteUser();
        favoriteUser.setFavoriteNo("fav123");
        favoriteUser.setUserId(1);
        favoriteUser.setIsFavorite("1");

        List<FavoriteUser> favoriteUsers = new ArrayList<>();
        FavoriteUser user = new FavoriteUser();
        user.setFavoriteNo("fav123");
        user.setUserId(1);
        user.setIsFavorite("1");
        favoriteUsers.add(user);
        when(favoriteUserMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(favoriteUsers);

        // When
        R result = controller.getAll(favoriteUser);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertFalse(((List<?>) result.getData()).isEmpty());
        verify(favoriteUserMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
    }

    @Test
    void testUpdate() {
        // Given
        List<FavoriteUser> favoriteUsers = new ArrayList<>();
        FavoriteUser user = new FavoriteUser();
        user.setId(1);
        favoriteUsers.add(user);
        when(favoriteUserService.updateBatchById(anyList())).thenReturn(true);

        // When
        R result = controller.update(favoriteUsers);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(favoriteUserService, times(1)).updateBatchById(anyList());
    }

    @Test
    void testSaveBatch() {
        // Given
        List<FavoriteUser> favoriteUsers = new ArrayList<>();
        FavoriteUser user = new FavoriteUser();
        user.setFavoriteNo("fav123");
        user.setUserId(1);
        favoriteUsers.add(user);

        when(favoriteUserService.count(any())).thenReturn(0);
        when(favoriteUserService.saveOrUpdateBatch(anyList())).thenReturn(true);

        // When
        R result = controller.saveBatch(favoriteUsers);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(favoriteUserService, times(1)).count(any());
        verify(favoriteUserService, times(1)).saveOrUpdateBatch(anyList());
    }

    @Test
    void testAdd() {
        // Given
        FavoriteUser favoriteUser = new FavoriteUser();
        favoriteUser.setFavoriteNo("fav123");
        when(favoriteUserMapper.insert(any(FavoriteUser.class))).thenReturn(1);

        // When
        R result = controller.add(favoriteUser);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(favoriteUserMapper, times(1)).insert(any(FavoriteUser.class));
    }

    @Test
    void testDelete() {
        // Given
        Integer id = 1;
        when(favoriteUserMapper.deleteById(id)).thenReturn(1);

        // When
        R result = controller.delete(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(favoriteUserMapper, times(1)).deleteById(id);
    }
}