package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineReqVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineReqVo2;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineVo;
import com.goodyear.xiot.device.srv.entity.XiotDevOffline;
import com.goodyear.xiot.device.srv.mapper.XiotDevOfflineMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class XiotDevOfflineServiceImplImproveCoverageTest {

    @Spy
    @InjectMocks
    private XiotDevOfflineServiceImpl offlineService;

    @Mock
    private XiotDevOfflineMapper offlineMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(offlineService, offlineMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testPageByDateTime() throws IOException {
        // Given
        XiotDevOfflineReqVo reqVo = new XiotDevOfflineReqVo();
        reqVo.setKeyword("test");
        reqVo.setStartDate(LocalDateTime.now().minusDays(1));
        reqVo.setEndDate(LocalDateTime.now());

        Page<XiotDevOfflineVo> page = new Page<>();
        Page<XiotDevOfflineVo> expectedPage = new Page<>();

        when(offlineMapper.page(any(Page.class), any(QueryWrapper.class))).thenReturn(expectedPage);

        // When
        Page<XiotDevOfflineVo> result = offlineService.pageByDateTime(reqVo, page);

        // Then
        assertNotNull(result);
        verify(offlineMapper, times(1)).page(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testPageByDateTimeWithNullDates() throws IOException {
        // Given
        XiotDevOfflineReqVo reqVo = new XiotDevOfflineReqVo();
        reqVo.setKeyword("test");

        Page<XiotDevOfflineVo> page = new Page<>();
        Page<XiotDevOfflineVo> expectedPage = new Page<>();

        when(offlineMapper.page(any(Page.class), any(QueryWrapper.class))).thenReturn(expectedPage);

        // When
        Page<XiotDevOfflineVo> result = offlineService.pageByDateTime(reqVo, page);

        // Then
        assertNotNull(result);
        verify(offlineMapper, times(1)).page(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testPageByDateTimeWithEmptyKeyword() throws IOException {
        // Given
        XiotDevOfflineReqVo reqVo = new XiotDevOfflineReqVo();
        reqVo.setKeyword("");
        reqVo.setStartDate(LocalDateTime.now().minusDays(1));
        reqVo.setEndDate(LocalDateTime.now());

        Page<XiotDevOfflineVo> page = new Page<>();
        Page<XiotDevOfflineVo> expectedPage = new Page<>();

        when(offlineMapper.page(any(Page.class), any(QueryWrapper.class))).thenReturn(expectedPage);

        // When
        Page<XiotDevOfflineVo> result = offlineService.pageByDateTime(reqVo, page);

        // Then
        assertNotNull(result);
        verify(offlineMapper, times(1)).page(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testPageByDateTimeWithNullKeyword() throws IOException {
        // Given
        XiotDevOfflineReqVo reqVo = new XiotDevOfflineReqVo();
        reqVo.setKeyword(null);
        reqVo.setStartDate(LocalDateTime.now().minusDays(1));
        reqVo.setEndDate(LocalDateTime.now());

        Page<XiotDevOfflineVo> page = new Page<>();
        Page<XiotDevOfflineVo> expectedPage = new Page<>();

        when(offlineMapper.page(any(Page.class), any(QueryWrapper.class))).thenReturn(expectedPage);

        // When
        Page<XiotDevOfflineVo> result = offlineService.pageByDateTime(reqVo, page);

        // Then
        assertNotNull(result);
        verify(offlineMapper, times(1)).page(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testPageByDate() throws IOException {
        // Given
        XiotDevOfflineReqVo2 reqVo = new XiotDevOfflineReqVo2();
        reqVo.setKeyword("test");
        reqVo.setStartDate(LocalDate.now().minusDays(1));
        reqVo.setEndDate(LocalDate.now());

        Page<XiotDevOfflineVo> page = new Page<>();
        Page<XiotDevOfflineVo> expectedPage = new Page<>();

        when(offlineMapper.page(any(Page.class), any(QueryWrapper.class))).thenReturn(expectedPage);

        // When
        Page<XiotDevOfflineVo> result = offlineService.pageByDate(reqVo, page);

        // Then
        assertNotNull(result);
        verify(offlineMapper, times(1)).page(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testPageByDateWithNullDates() throws IOException {
        // Given
        XiotDevOfflineReqVo2 reqVo = new XiotDevOfflineReqVo2();
        reqVo.setKeyword("test");

        Page<XiotDevOfflineVo> page = new Page<>();
        Page<XiotDevOfflineVo> expectedPage = new Page<>();

        when(offlineMapper.page(any(Page.class), any(QueryWrapper.class))).thenReturn(expectedPage);

        // When
        Page<XiotDevOfflineVo> result = offlineService.pageByDate(reqVo, page);

        // Then
        assertNotNull(result);
        verify(offlineMapper, times(1)).page(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testPageByDateWithEmptyKeyword() throws IOException {
        // Given
        XiotDevOfflineReqVo2 reqVo = new XiotDevOfflineReqVo2();
        reqVo.setKeyword("");
        reqVo.setStartDate(LocalDate.now().minusDays(1));
        reqVo.setEndDate(LocalDate.now());

        Page<XiotDevOfflineVo> page = new Page<>();
        Page<XiotDevOfflineVo> expectedPage = new Page<>();

        when(offlineMapper.page(any(Page.class), any(QueryWrapper.class))).thenReturn(expectedPage);

        // When
        Page<XiotDevOfflineVo> result = offlineService.pageByDate(reqVo, page);

        // Then
        assertNotNull(result);
        verify(offlineMapper, times(1)).page(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testPageByDateWithNullKeyword() throws IOException {
        // Given
        XiotDevOfflineReqVo2 reqVo = new XiotDevOfflineReqVo2();
        reqVo.setKeyword(null);
        reqVo.setStartDate(LocalDate.now().minusDays(1));
        reqVo.setEndDate(LocalDate.now());

        Page<XiotDevOfflineVo> page = new Page<>();
        Page<XiotDevOfflineVo> expectedPage = new Page<>();

        when(offlineMapper.page(any(Page.class), any(QueryWrapper.class))).thenReturn(expectedPage);

        // When
        Page<XiotDevOfflineVo> result = offlineService.pageByDate(reqVo, page);

        // Then
        assertNotNull(result);
        verify(offlineMapper, times(1)).page(any(Page.class), any(QueryWrapper.class));
    }
}