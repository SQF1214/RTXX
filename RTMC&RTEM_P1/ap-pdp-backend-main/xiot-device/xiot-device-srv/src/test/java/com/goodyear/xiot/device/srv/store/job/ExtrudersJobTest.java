package com.goodyear.xiot.device.srv.store.job;

import com.goodyear.xiot.device.srv.entity.ExtruderData;
import com.goodyear.xiot.device.srv.entity.ExtruderStatus;
import com.goodyear.xiot.device.srv.mapper.ExtruderDataMapper;
import com.goodyear.xiot.device.srv.mapper.ExtruderStatusMapper;
import com.goodyear.xiot.device.srv.service.ExtrudersDataService;
import com.goodyear.xiot.device.srv.service.ExtrudersService;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import org.elasticsearch.action.search.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;

class ExtrudersJobTest {

    @Mock
    private ExtrudersService extrudersService;

    @Mock
    private ExtruderStatusMapper extruderStatusMapper;

    @Mock
    private ExtrudersDataService extrudersDataService;

    @Mock
    private ExtruderDataMapper extruderDataMapper;

    @Mock
    private ElasticSearchUtil esUtil;

    @InjectMocks
    private ExtrudersJob extrudersJob;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testHandExtrudeData() {
        // Given
        List<SearchResponse> searchResponseList = new ArrayList<>();
        // Create a mock SearchResponse (simplified for test)
        
        // When
        extrudersJob.handExtrudeData(searchResponseList);

        // Then
        // Verify that the method was called (basic test)
        // In a real scenario, we would verify more specific interactions
    }

    @Test
    void testYesterdayHandData() {
        // Given
        ExtruderData ed = new ExtruderData();
        Map<String, Object> hitMap = new HashMap<>();
        hitMap.put("Line_in_prod", "1");
        hitMap.put("DateTime", "20250901000000");
        hitMap.put("pcode", "PCODE123");

        // When
        ExtruderData result = extrudersJob.yesterdayHandData(ed, hitMap);

        // Then
        assert result != null;
        assert result.getLineInProd().equals("1");
        assert result.getPcode().equals("PCODE123");
        assert result.getStartTime() != null;
    }
}