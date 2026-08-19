package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import com.goodyear.xiot.device.srv.mapper.PmSettingMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PmSettingServiceImplImproveCoverageTest {

    @InjectMocks
    private PmSettingServiceImpl pmSettingService;

    @Mock
    private PmSettingMapper pmSettingMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(pmSettingService, pmSettingMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testSavePmSetting() {
        // Given
        PmSetting pmSetting = new PmSetting();
        pmSetting.setId(1L);
        pmSetting.setPmNum(2.5);
        pmSetting.setPmDate(LocalDate.of(2025, 10, 21));
        pmSetting.setStartTime(LocalDateTime.of(2025, 10, 21, 9, 0));
        pmSetting.setEndTime(LocalDateTime.of(2025, 10, 21, 11, 30));

        when(pmSettingMapper.insert(pmSetting)).thenReturn(1);

        // When
        boolean result = pmSettingService.save(pmSetting);

        // Then
        assertTrue(result);
        verify(pmSettingMapper, times(1)).insert(pmSetting);
    }

    @Test
    void testUpdatePmSetting() {
        // Given
        PmSetting pmSetting = new PmSetting();
        pmSetting.setId(1L);
        pmSetting.setPmNum(3.0);
        pmSetting.setPmDate(LocalDate.of(2025, 10, 22));
        pmSetting.setStartTime(LocalDateTime.of(2025, 10, 22, 10, 0));
        pmSetting.setEndTime(LocalDateTime.of(2025, 10, 22, 13, 0));

        when(pmSettingMapper.updateById(pmSetting)).thenReturn(1);

        // When
        boolean result = pmSettingService.updateById(pmSetting);

        // Then
        assertTrue(result);
        verify(pmSettingMapper, times(1)).updateById(pmSetting);
    }

    @Test
    void testGetPmSettingById() {
        // Given
        Long id = 1L;
        PmSetting pmSetting = new PmSetting();
        pmSetting.setId(id);
        pmSetting.setPmNum(2.5);
        pmSetting.setPmDate(LocalDate.of(2025, 10, 21));
        pmSetting.setStartTime(LocalDateTime.of(2025, 10, 21, 9, 0));
        pmSetting.setEndTime(LocalDateTime.of(2025, 10, 21, 11, 30));

        when(pmSettingMapper.selectById(id)).thenReturn(pmSetting);

        // When
        PmSetting result = pmSettingService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals(2.5, result.getPmNum());
        assertEquals(LocalDate.of(2025, 10, 21), result.getPmDate());
        assertEquals(LocalDateTime.of(2025, 10, 21, 9, 0), result.getStartTime());
        assertEquals(LocalDateTime.of(2025, 10, 21, 11, 30), result.getEndTime());
        verify(pmSettingMapper, times(1)).selectById(id);
    }

    @Test
    void testRemovePmSettingById() {
        // Given
        Long id = 1L;
        when(pmSettingMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = pmSettingService.removeById(id);

        // Then
        assertTrue(result);
        verify(pmSettingMapper, times(1)).deleteById(id);
    }
}