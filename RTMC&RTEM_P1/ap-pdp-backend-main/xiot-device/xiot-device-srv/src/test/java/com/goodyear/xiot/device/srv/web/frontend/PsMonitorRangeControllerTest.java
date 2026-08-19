package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.srv.web.share.vo.RangeVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorRangeAddVo;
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

class PsMonitorRangeControllerTest {

    @Mock
    private PsMonitorRangeService rangeService;

    @Mock
    private PsMonitorPosService posService;

    @InjectMocks
    private PsMonitorRangeController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testPage() {
        // Given
        String systemtype = "type1";
        List<RangeVo> rangeVos = new ArrayList<>();
        RangeVo rangeVo = new RangeVo();
        rangeVo.setMonitorRangeName("Test Range");
        rangeVos.add(rangeVo);
        when(rangeService.listRange(systemtype)).thenReturn(rangeVos);

        // When
        R<List<RangeVo>> result = controller.page(systemtype);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertFalse(result.getData().isEmpty());
        assertEquals("Test Range", result.getData().get(0).getMonitorRangeName());
        verify(rangeService, times(1)).listRange(systemtype);
    }

    /*
    @Test
    void testAdd() {
        // Given
        PsMonitorRangeAddVo psMonitorRange = new PsMonitorRangeAddVo();
        psMonitorRange.setMonitorRangeId(1L);

        // When
        R<PsMonitorRange> result = controller.add(psMonitorRange);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
    }
    */

    /*
    @Test
    void testUpdate() {
        // Given
        PsMonitorRangeAddVo psMonitorRange = new PsMonitorRangeAddVo();
        psMonitorRange.setMonitorRangeId(1L);
        psMonitorRange.setMonitorRangeName("Updated Name");

        // When
        R<PsMonitorRangeAddVo> result = controller.update(psMonitorRange);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
    }
    */



    @Test
    void testDelete() {
        // Given
        Long rangeId = 1L;
        when(rangeService.count(any())).thenReturn(0);
        when(posService.count(any())).thenReturn(0);
        when(rangeService.removeById(rangeId)).thenReturn(true);

        // When
        R<Long> result = controller.delete(rangeId);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertEquals(rangeId, result.getData());
        verify(rangeService, times(1)).count(any());
        verify(posService, times(1)).count(any());
        verify(rangeService, times(1)).removeById(rangeId);
    }
}