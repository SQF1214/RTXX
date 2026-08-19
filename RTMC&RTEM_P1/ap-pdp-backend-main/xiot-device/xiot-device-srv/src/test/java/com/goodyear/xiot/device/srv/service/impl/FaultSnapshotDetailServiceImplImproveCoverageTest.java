package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.mapper.FaultSnapshotDetailMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FaultSnapshotDetailServiceImplImproveCoverageTest {

    @InjectMocks
    private FaultSnapshotDetailServiceImpl faultSnapshotDetailService;

    @Mock
    private FaultSnapshotDetailMapper faultSnapshotDetailMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(faultSnapshotDetailService, faultSnapshotDetailMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testSaveFaultSnapshotDetail() {
        // Given
        FaultSnapshotDetail faultSnapshotDetail = new FaultSnapshotDetail();
        faultSnapshotDetail.setId(1L);
        faultSnapshotDetail.setSnapshotId(100L);
        faultSnapshotDetail.setEquipmentPartName("Motor");
        faultSnapshotDetail.setEquipmentName("Pump");
        faultSnapshotDetail.setSubPartName("Bearing");
        faultSnapshotDetail.setArea("Zone A");
        faultSnapshotDetail.setSensorId("S-001");
        faultSnapshotDetail.setDataPointId("DP-001");
        faultSnapshotDetail.setAlarmConId(200L);
        faultSnapshotDetail.setSyncType("Manual");
        faultSnapshotDetail.setCreateTime(new Date());
        faultSnapshotDetail.setUpdateTime(new Date());

        when(faultSnapshotDetailMapper.insert(faultSnapshotDetail)).thenReturn(1);

        // When
        boolean result = faultSnapshotDetailService.save(faultSnapshotDetail);

        // Then
        assertTrue(result);
        verify(faultSnapshotDetailMapper, times(1)).insert(faultSnapshotDetail);
    }

    @Test
    void testUpdateFaultSnapshotDetail() {
        // Given
        FaultSnapshotDetail faultSnapshotDetail = new FaultSnapshotDetail();
        faultSnapshotDetail.setId(1L);
        faultSnapshotDetail.setSnapshotId(100L);
        faultSnapshotDetail.setEquipmentPartName("Motor");
        faultSnapshotDetail.setEquipmentName("Pump");
        faultSnapshotDetail.setSubPartName("Bearing");
        faultSnapshotDetail.setArea("Zone A");
        faultSnapshotDetail.setSensorId("S-001");
        faultSnapshotDetail.setDataPointId("DP-001");
        faultSnapshotDetail.setAlarmConId(200L);
        faultSnapshotDetail.setSyncType("Auto");
        faultSnapshotDetail.setUpdateTime(new Date());

        when(faultSnapshotDetailMapper.updateById(faultSnapshotDetail)).thenReturn(1);

        // When
        boolean result = faultSnapshotDetailService.updateById(faultSnapshotDetail);

        // Then
        assertTrue(result);
        verify(faultSnapshotDetailMapper, times(1)).updateById(faultSnapshotDetail);
    }

    @Test
    void testGetFaultSnapshotDetailById() {
        // Given
        Long id = 1L;
        FaultSnapshotDetail faultSnapshotDetail = new FaultSnapshotDetail();
        faultSnapshotDetail.setId(id);
        faultSnapshotDetail.setSnapshotId(100L);
        faultSnapshotDetail.setEquipmentPartName("Motor");
        faultSnapshotDetail.setEquipmentName("Pump");
        faultSnapshotDetail.setSubPartName("Bearing");
        faultSnapshotDetail.setArea("Zone A");
        faultSnapshotDetail.setSensorId("S-001");
        faultSnapshotDetail.setDataPointId("DP-001");
        faultSnapshotDetail.setAlarmConId(200L);
        faultSnapshotDetail.setSyncType("Manual");

        when(faultSnapshotDetailMapper.selectById(id)).thenReturn(faultSnapshotDetail);

        // When
        FaultSnapshotDetail result = faultSnapshotDetailService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("Motor", result.getEquipmentPartName());
        assertEquals("Pump", result.getEquipmentName());
        assertEquals("Bearing", result.getSubPartName());
        assertEquals("Zone A", result.getArea());
        assertEquals("S-001", result.getSensorId());
        assertEquals("DP-001", result.getDataPointId());
        assertEquals(Long.valueOf(200L), result.getAlarmConId());
        assertEquals("Manual", result.getSyncType());
        verify(faultSnapshotDetailMapper, times(1)).selectById(id);
    }

    @Test
    void testRemoveFaultSnapshotDetailById() {
        // Given
        Long id = 1L;
        when(faultSnapshotDetailMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = faultSnapshotDetailService.removeById(id);

        // Then
        assertTrue(result);
        verify(faultSnapshotDetailMapper, times(1)).deleteById(id);
    }
}