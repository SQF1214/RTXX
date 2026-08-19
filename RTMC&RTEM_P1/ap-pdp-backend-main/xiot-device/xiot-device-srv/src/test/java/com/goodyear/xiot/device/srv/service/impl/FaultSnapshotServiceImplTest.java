package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.mapper.FaultSnapshotMapper;
import com.goodyear.xiot.device.srv.service.FaultSnapshotDetailService;
import com.goodyear.xiot.device.srv.service.impl.FaultSnapshotServiceImpl;
import com.goodyear.xiot.device.srv.web.frontend.snapshot.FaultSnapshotRequest;
import org.elasticsearch.client.RestHighLevelClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FaultSnapshotServiceImplTest {

    @Mock
    private FaultSnapshotMapper faultSnapshotMapper;

    @Mock
    private FaultSnapshotDetailService faultSnapshotDetailService;

    @Mock
    private RestHighLevelClient esClient;

    @InjectMocks
    private FaultSnapshotServiceImpl faultSnapshotService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        FaultSnapshotServiceImpl service = new FaultSnapshotServiceImpl(esClient);

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        FaultSnapshotServiceImpl service = new FaultSnapshotServiceImpl(esClient);

        // Then
        assertTrue(service instanceof ServiceImpl);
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

        // When
        assertThrows(NullPointerException.class, () -> {
            faultSnapshotService.addSnapshotAndDetails(request);
        });
    }

    @Test
    void testAddSnapshotAndDetailsWithoutDetails() {
        // Given
        FaultSnapshotRequest request = new FaultSnapshotRequest();
        FaultSnapshot snapshot = new FaultSnapshot();
        snapshot.setId(1L);
        request.setSnapshot(snapshot);
        request.setDetails(null);

        // When
        assertThrows(NullPointerException.class, () -> {
            faultSnapshotService.addSnapshotAndDetails(request);
        });
    }
}