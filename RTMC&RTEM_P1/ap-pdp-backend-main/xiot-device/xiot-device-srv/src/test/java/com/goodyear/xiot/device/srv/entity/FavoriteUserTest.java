package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.FavoriteUser;
import org.junit.jupiter.api.Test;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.*;

class FavoriteUserTest {

    @Test
    void testFavoriteUserGettersAndSetters() {
        // Given
        FavoriteUser user = new FavoriteUser();

        // When
        user.setId(1);
        user.setFavoriteNo("FAV123");
        user.setSort("1");
        user.setUserId(100);
        user.setIsFavorite("0");

        // Then
        assertEquals(1, user.getId());
        assertEquals("FAV123", user.getFavoriteNo());
        assertEquals("1", user.getSort());
        assertEquals(100, user.getUserId());
        assertEquals("0", user.getIsFavorite());
    }

    @Test
    void testFavoriteUserPkVal() {
        // Given
        FavoriteUser user = new FavoriteUser();
        user.setId(1);

        // When
        Serializable pkVal = user.pkVal();

        // Then
        assertEquals(1, pkVal);
    }

    @Test
    void testFavoriteUserDefaultValues() {
        // Given
        FavoriteUser user = new FavoriteUser();

        // When & Then
        assertNull(user.getId());
        assertNull(user.getFavoriteNo());
        assertNull(user.getSort());
        assertNull(user.getUserId());
        assertNull(user.getIsFavorite());
    }
}