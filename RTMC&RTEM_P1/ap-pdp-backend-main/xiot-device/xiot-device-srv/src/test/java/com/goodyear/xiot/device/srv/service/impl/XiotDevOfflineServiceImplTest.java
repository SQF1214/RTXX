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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class XiotDevOfflineServiceImplTest {

    @InjectMocks
    private XiotDevOfflineServiceImpl offlineService;

    @Mock
    private XiotDevOfflineMapper offlineMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testPageByDateTime() {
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
    void testPageByDateTimeWithNullDates() {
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
    void testPageByDate() {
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
    void testPageByDateWithNullDates() {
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
}