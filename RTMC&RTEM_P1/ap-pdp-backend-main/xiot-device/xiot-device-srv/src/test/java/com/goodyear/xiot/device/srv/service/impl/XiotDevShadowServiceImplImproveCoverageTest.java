package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.entity.XiotDevShadow;
import com.goodyear.xiot.device.srv.mapper.XiotDevShadowMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class XiotDevShadowServiceImplImproveCoverageTest {

    @Spy
    @InjectMocks
    private XiotDevShadowServiceImpl shadowService;

    @Mock
    private XiotDevShadowMapper shadowMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(shadowService, shadowMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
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
    void testSaveShadowWithFalseResult() {
        // Given
        XiotDevShadow shadow = new XiotDevShadow();
        shadow.setId(1);
        shadow.setDevNo("DEV001");

        when(shadowMapper.insert(any(XiotDevShadow.class))).thenReturn(0);

        // When
        boolean result = shadowService.save(shadow);

        // Then
        assertFalse(result);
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
    void testUpdateShadowWithFalseResult() {
        // Given
        XiotDevShadow shadow = new XiotDevShadow();
        shadow.setId(1);
        shadow.setDevNo("UPDATED001");

        when(shadowMapper.updateById(any(XiotDevShadow.class))).thenReturn(0);

        // When
        boolean result = shadowService.updateById(shadow);

        // Then
        assertFalse(result);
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
    void testRemoveShadowWithFalseResult() {
        // Given
        Integer shadowId = 1;

        when(shadowMapper.deleteById(shadowId)).thenReturn(0);

        // When
        boolean result = shadowService.removeById(shadowId);

        // Then
        assertFalse(result);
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

    @Test
    void testGetShadowByIdWithNullResult() {
        // Given
        Integer shadowId = 1;

        when(shadowMapper.selectById(shadowId)).thenReturn(null);

        // When
        XiotDevShadow result = shadowService.getById(shadowId);

        // Then
        assertNull(result);
        verify(shadowMapper, times(1)).selectById(shadowId);
    }

    @Test
    void testListAllShadows() {
        // Given
        List<XiotDevShadow> shadowList = new ArrayList<>();
        XiotDevShadow shadow1 = new XiotDevShadow();
        shadow1.setId(1);
        shadow1.setDevNo("DEV001");
        shadowList.add(shadow1);

        XiotDevShadow shadow2 = new XiotDevShadow();
        shadow2.setId(2);
        shadow2.setDevNo("DEV002");
        shadowList.add(shadow2);

        when(shadowMapper.selectList(any())).thenReturn(shadowList);

        // When
        List<XiotDevShadow> result = shadowService.list();

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        verify(shadowMapper, times(1)).selectList(any());
    }

    @Test
    void testListAllShadowsEmptyResult() {
        // Given
        when(shadowMapper.selectList(any())).thenReturn(new ArrayList<>());

        // When
        List<XiotDevShadow> result = shadowService.list();

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(shadowMapper, times(1)).selectList(any());
    }
}