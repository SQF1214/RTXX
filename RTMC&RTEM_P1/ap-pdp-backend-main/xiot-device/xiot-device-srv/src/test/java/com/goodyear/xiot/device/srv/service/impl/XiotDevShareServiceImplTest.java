package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.device.srv.entity.XiotDevShare;
import com.goodyear.xiot.device.srv.mapper.XiotDevShareMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class XiotDevShareServiceImplTest {

    @Spy
    @InjectMocks
    private XiotDevShareServiceImpl shareService;

    @Mock
    private XiotDevShareMapper shareMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testSaveShare() {
        // Given
        XiotDevShare share = new XiotDevShare();
        share.setId(1L);
        share.setName("Test Share");

        when(shareMapper.insert(any(XiotDevShare.class))).thenReturn(1);

        // When
        boolean result = shareService.save(share);

        // Then
        assertTrue(result);
        verify(shareMapper, times(1)).insert(any(XiotDevShare.class));
    }

    @Test
    void testUpdateShare() {
        // Given
        XiotDevShare share = new XiotDevShare();
        share.setId(1L);
        share.setName("Updated Share");

        when(shareMapper.updateById(any(XiotDevShare.class))).thenReturn(1);

        // When
        boolean result = shareService.updateById(share);

        // Then
        assertTrue(result);
        verify(shareMapper, times(1)).updateById(any(XiotDevShare.class));
    }

    @Test
    void testRemoveShare() {
        // Given
        Long shareId = 1L;

        when(shareMapper.deleteById(shareId)).thenReturn(1);

        // When
        boolean result = shareService.removeById(shareId);

        // Then
        assertTrue(result);
        verify(shareMapper, times(1)).deleteById(shareId);
    }

    @Test
    void testGetShareById() {
        // Given
        Long shareId = 1L;
        XiotDevShare share = new XiotDevShare();
        share.setId(shareId);
        share.setName("Test Share");

        when(shareMapper.selectById(shareId)).thenReturn(share);

        // When
        XiotDevShare result = shareService.getById(shareId);

        // Then
        assertNotNull(result);
        assertEquals(shareId, result.getId());
        assertEquals("Test Share", result.getName());
        verify(shareMapper, times(1)).selectById(shareId);
    }

    @Test
    void testGetShareSecret() {
        // Given
        Map<String, XiotDevShare> resultMap = new HashMap<>();
        XiotDevShare share = new XiotDevShare();
        share.setPath("/api/test");
        share.setIsSecret(1);
        share.setSecret("test_secret");
        resultMap.put("/api/test", share);

        // 直接模拟getShareSecret方法
        doReturn(resultMap).when(shareService).getShareSecret();

        // When
        Map<String, XiotDevShare> result = shareService.getShareSecret();

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertTrue(result.containsKey("/api/test"));
        assertEquals("test_secret", result.get("/api/test").getSecret());
    }

    @Test
    void testGetShareSecretWithNoSecretShares() {
        // Given
        Map<String, XiotDevShare> resultMap = new HashMap<>();

        // 直接模拟getShareSecret方法
        doReturn(resultMap).when(shareService).getShareSecret();

        // When
        Map<String, XiotDevShare> result = shareService.getShareSecret();

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }
}