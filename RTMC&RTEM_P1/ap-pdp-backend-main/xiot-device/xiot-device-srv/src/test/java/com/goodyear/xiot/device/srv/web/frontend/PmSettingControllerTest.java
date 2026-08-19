package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import com.goodyear.xiot.device.srv.mapper.PmSettingMapper;
import com.goodyear.xiot.device.srv.service.PmSettingService;
import com.goodyear.xiot.alarm.api.model.vo.PmSettingVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PmSettingControllerTest {

    @Mock
    private PmSettingService pmSettingService;

    @Mock
    private PmSettingMapper pmSettingMapper;

    @InjectMocks
    private PmSettingController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetPmSettingById() {
        // Given
        Long id = 1L;
        PmSetting pmSetting = new PmSetting();
        pmSetting.setId(id);
        pmSetting.setPmDate(LocalDate.now());
        
        when(pmSettingService.getById(id)).thenReturn(pmSetting);

        // When
        R<PmSetting> result = controller.getPmSettingById(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(id, result.getData().getId());
    }

    @Test
    void testDeletePmSetting() {
        // Given
        Long id = 1L;
        when(pmSettingService.removeById(id)).thenReturn(true);

        // When
        R result = controller.deletePmSetting(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(pmSettingService, times(1)).removeById(id);
    }

    @Test
    void testPage() {
        // Given
        PmSettingVo pmsVo = new PmSettingVo();
        Long current = 1L;
        Long size = 10L;
        
        Page<PmSetting> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        
        when(pmSettingMapper.pagePmSetting(any(Page.class), any(PmSettingVo.class))).thenReturn(page);

        // When
        R<Page<PmSetting>> result = controller.page(pmsVo, current, size);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(current, result.getData().getCurrent());
        assertEquals(size, result.getData().getSize());
    }

    @Test
    void testAddPmSettingWithValidData() {
        // Given
        PmSetting pmSetting = new PmSetting();
        LocalDateTime startTime = LocalDateTime.now().withHour(9).withMinute(0).withSecond(0);
        LocalDateTime endTime = LocalDateTime.now().withHour(17).withMinute(0).withSecond(0);
        pmSetting.setStartTime(startTime);
        pmSetting.setEndTime(endTime);
        
        when(pmSettingService.count(any())).thenReturn(0);
        when(pmSettingService.saveOrUpdate(any(PmSetting.class))).thenReturn(true);

        // When
        R result = controller.addPmSetting(pmSetting);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
    }
}