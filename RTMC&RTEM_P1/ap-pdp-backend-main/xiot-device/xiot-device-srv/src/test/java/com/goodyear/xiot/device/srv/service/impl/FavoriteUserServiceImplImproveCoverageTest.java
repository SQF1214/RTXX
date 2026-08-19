package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.FavoriteUser;
import com.goodyear.xiot.device.srv.mapper.FavoriteUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FavoriteUserServiceImplImproveCoverageTest {

    @InjectMocks
    private FavoriteUserServiceImpl favoriteUserService;

    @Mock
    private FavoriteUserMapper favoriteUserMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(favoriteUserService, favoriteUserMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testSaveFavoriteUser() {
        // Given
        FavoriteUser favoriteUser = new FavoriteUser();
        favoriteUser.setId(1);
        favoriteUser.setFavoriteNo("Fav001");
        favoriteUser.setSort("1");
        favoriteUser.setUserId(100);
        favoriteUser.setIsFavorite("1");

        when(favoriteUserMapper.insert(favoriteUser)).thenReturn(1);

        // When
        boolean result = favoriteUserService.save(favoriteUser);

        // Then
        assertTrue(result);
        verify(favoriteUserMapper, times(1)).insert(favoriteUser);
    }

    @Test
    void testUpdateFavoriteUser() {
        // Given
        FavoriteUser favoriteUser = new FavoriteUser();
        favoriteUser.setId(1);
        favoriteUser.setFavoriteNo("Fav002");
        favoriteUser.setSort("2");
        favoriteUser.setUserId(101);
        favoriteUser.setIsFavorite("0");

        when(favoriteUserMapper.updateById(favoriteUser)).thenReturn(1);

        // When
        boolean result = favoriteUserService.updateById(favoriteUser);

        // Then
        assertTrue(result);
        verify(favoriteUserMapper, times(1)).updateById(favoriteUser);
    }

    @Test
    void testGetFavoriteUserById() {
        // Given
        Integer id = 1;
        FavoriteUser favoriteUser = new FavoriteUser();
        favoriteUser.setId(id);
        favoriteUser.setFavoriteNo("Fav001");
        favoriteUser.setSort("1");
        favoriteUser.setUserId(100);
        favoriteUser.setIsFavorite("1");

        when(favoriteUserMapper.selectById(id)).thenReturn(favoriteUser);

        // When
        FavoriteUser result = favoriteUserService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("Fav001", result.getFavoriteNo());
        assertEquals("1", result.getSort());
        assertEquals(Integer.valueOf(100), result.getUserId());
        assertEquals("1", result.getIsFavorite());
        verify(favoriteUserMapper, times(1)).selectById(id);
    }

    @Test
    void testRemoveFavoriteUserById() {
        // Given
        Integer id = 1;
        when(favoriteUserMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = favoriteUserService.removeById(id);

        // Then
        assertTrue(result);
        verify(favoriteUserMapper, times(1)).deleteById(id);
    }
}