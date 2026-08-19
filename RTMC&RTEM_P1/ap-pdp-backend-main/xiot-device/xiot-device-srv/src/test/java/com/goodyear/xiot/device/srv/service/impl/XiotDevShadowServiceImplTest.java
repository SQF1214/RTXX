package com.goodyear.xiot.device.srv.service.impl;

import com.goodyear.xiot.device.srv.entity.XiotDevShadow;
import com.goodyear.xiot.device.srv.mapper.XiotDevShadowMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class XiotDevShadowServiceImplTest {

    @InjectMocks
    private XiotDevShadowServiceImpl shadowService;

    @Mock
    private XiotDevShadowMapper shadowMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testSaveShadow() {
        // Given
        XiotDevShadow shadow = new XiotDevShadow();
        shadow.setId(1);
        shadow.setDevNo("DEV001");

        when(shadowMapper.insert(any(XiotDevShadow.class))).thenReturn(1);

        // When
        boolean result = shadowService.save(shadow);

        // Then
        assertTrue(result);
        verify(shadowMapper, times(1)).insert(any(XiotDevShadow.class));
    }

    @Test
    void testUpdateShadow() {
        // Given
        XiotDevShadow shadow = new XiotDevShadow();
        shadow.setId(1);
        shadow.setDevNo("UPDATED001");

        when(shadowMapper.updateById(any(XiotDevShadow.class))).thenReturn(1);

        // When
        boolean result = shadowService.updateById(shadow);

        // Then
        assertTrue(result);
        verify(shadowMapper, times(1)).updateById(any(XiotDevShadow.class));
    }

    @Test
    void testRemoveShadow() {
        // Given
        Integer shadowId = 1;

        when(shadowMapper.deleteById(shadowId)).thenReturn(1);

        // When
        boolean result = shadowService.removeById(shadowId);

        // Then
        assertTrue(result);
        verify(shadowMapper, times(1)).deleteById(shadowId);
    }

    @Test
    void testGetShadowById() {
        // Given
        Integer shadowId = 1;
        XiotDevShadow shadow = new XiotDevShadow();
        shadow.setId(shadowId);
        shadow.setDevNo("DEV001");

        when(shadowMapper.selectById(shadowId)).thenReturn(shadow);

        // When
        XiotDevShadow result = shadowService.getById(shadowId);

        // Then
        assertNotNull(result);
        assertEquals(shadowId, result.getId());
        assertEquals("DEV001", result.getDevNo());
        verify(shadowMapper, times(1)).selectById(shadowId);
    }
}