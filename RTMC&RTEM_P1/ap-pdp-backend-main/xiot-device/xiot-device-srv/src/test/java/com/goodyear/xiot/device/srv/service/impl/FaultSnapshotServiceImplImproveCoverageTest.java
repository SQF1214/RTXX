package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.mapper.FaultSnapshotMapper;
import com.goodyear.xiot.device.srv.service.FaultSnapshotDetailService;
import com.goodyear.xiot.device.srv.web.frontend.snapshot.FaultSnapshotRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class FaultSnapshotServiceImplImproveCoverageTest {

    @Mock
    private FaultSnapshotMapper faultSnapshotMapper;

    @Mock
    private FaultSnapshotDetailService faultSnapshotDetailService;

    private FaultSnapshotServiceImpl faultSnapshotService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        faultSnapshotService = new FaultSnapshotServiceImpl(null);
        ReflectionTestUtils.setField(faultSnapshotService, "baseMapper", faultSnapshotMapper);
        // 使用反射设置faultSnapshotDetailService字段
        ReflectionTestUtils.setField(faultSnapshotService, "faultSnapshotDetailService", faultSnapshotDetailService);
    }

    @Test
    void testAddSnapshotAndDetails() {
        // Given
        FaultSnapshotRequest request = new FaultSnapshotRequest();
        FaultSnapshot snapshot = new FaultSnapshot();
        snapshot.setId(1L);
        request.setSnapshot(snapshot);

        List<FaultSnapshotDetail> details = new ArrayList<>();
        FaultSnapshotDetail detail = new FaultSnapshotDetail();
        detail.setId(1L);
        details.add(detail);
        request.setDetails(details);

        when(faultSnapshotMapper.insert(any(FaultSnapshot.class))).thenReturn(1);
        when(faultSnapshotDetailService.saveBatch(anyList())).thenReturn(true);

        // When
        Long result = faultSnapshotService.addSnapshotAndDetails(request);

        // Then
        assertNotNull(result);
        assertEquals("0", snapshot.getSyncType()); // STATUS_PENDING
        assertEquals(1L, result);
        verify(faultSnapshotMapper, times(1)).insert(any(FaultSnapshot.class));
        verify(faultSnapshotDetailService, times(1)).saveBatch(anyList());
        assertEquals(1L, detail.getSnapshotId());
        assertEquals("0", detail.getSyncType()); // STATUS_PENDING
    }

    @Test
    void testAddSnapshotAndDetailsWithoutDetails() {
        // Given
        FaultSnapshotRequest request = new FaultSnapshotRequest();
        FaultSnapshot snapshot = new FaultSnapshot();
        snapshot.setId(1L);
        request.setSnapshot(snapshot);
        request.setDetails(null);

        when(faultSnapshotMapper.insert(any(FaultSnapshot.class))).thenReturn(1);

        // When
        Long result = faultSnapshotService.addSnapshotAndDetails(request);

        // Then
        assertNotNull(result);
        assertEquals("0", snapshot.getSyncType()); // STATUS_PENDING
        assertEquals(1L, result);
        verify(faultSnapshotMapper, times(1)).insert(any(FaultSnapshot.class));
        verify(faultSnapshotDetailService, times(0)).saveBatch(anyList());
    }

    @Test
    void testUpdateSnapshotAndDetails() {
        // Given
        FaultSnapshotRequest request = new FaultSnapshotRequest();
        FaultSnapshot snapshot = new FaultSnapshot();
        snapshot.setId(1L);
        request.setSnapshot(snapshot);

        List<FaultSnapshotDetail> details = new ArrayList<>();
        FaultSnapshotDetail detail = new FaultSnapshotDetail();
        detail.setId(1L);
        detail.setSnapshotId(1L);
        details.add(detail);
        request.setDetails(details);

        FaultSnapshot updatedSnapshot = new FaultSnapshot();
        updatedSnapshot.setId(1L);
        updatedSnapshot.setUpdateTime(new Date());

        when(faultSnapshotMapper.updateById(any(FaultSnapshot.class))).thenReturn(1);
        when(faultSnapshotDetailService.saveOrUpdateBatch(anyList())).thenReturn(true);
        when(faultSnapshotMapper.selectById(1L)).thenReturn(updatedSnapshot);
        when(faultSnapshotDetailService.listByIds(anyList())).thenReturn(details);

        // When
        FaultSnapshotRequest result = faultSnapshotService.updateSnapshotAndDetails(request);

        // Then
        assertNotNull(result);
        assertNotNull(result.getSnapshot());
        assertEquals(1, result.getDetails().size());
        verify(faultSnapshotMapper, times(1)).updateById(any(FaultSnapshot.class));
        verify(faultSnapshotDetailService, times(1)).saveOrUpdateBatch(anyList());
        verify(faultSnapshotMapper, times(1)).selectById(1L);
        verify(faultSnapshotDetailService, times(1)).listByIds(anyList());
    }

    @Test
    void testMigrateFaultData() {
        // Given
        Long snapshotId = 1L;
        Date startTime = new Date();
        Date endTime = new Date();

        List<FaultSnapshotDetail> details = new ArrayList<>();
        FaultSnapshotDetail detail = new FaultSnapshotDetail();
        detail.setId(1L);
        detail.setSnapshotId(snapshotId);
        detail.setDataPointId("dataPoint1");
        details.add(detail);

        when(faultSnapshotDetailService.list(any(LambdaQueryWrapper.class))).thenReturn(details);
        
        // 创建spy对象来mock migrateFaultDataSingle方法
        FaultSnapshotServiceImpl spyService = spy(faultSnapshotService);
        doNothing().when(spyService).migrateFaultDataSingle(any(FaultSnapshotDetail.class), any(Date.class), any(Date.class));

        // When & Then
        assertDoesNotThrow(() -> {
            spyService.migrateFaultData(snapshotId, startTime, endTime);
        });

        // Then
        verify(faultSnapshotDetailService, times(1)).list(any(LambdaQueryWrapper.class));
        verify(spyService, times(1)).migrateFaultDataSingle(any(FaultSnapshotDetail.class), any(Date.class), any(Date.class));
    }
}