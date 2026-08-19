package com.goodyear.xiot.device.srv.web.frontend;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.ExtruderData;
import com.goodyear.xiot.device.srv.mapper.ExtruderDataMapper;
import com.goodyear.xiot.device.srv.service.ExtrudersDataService;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.function.Consumer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExtrudersControllerTest {

    @Mock
    private ElasticSearchUtil esUtil;

    @Mock
    private ExtruderDataMapper extruderDataMapper;

    @Mock
    private ExtrudersDataService extrudersDataService;

    @InjectMocks
    private ExtrudersController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    /*
    @Test
    void testGetWorkStatus() {
        // Given
        SearchResponse searchResponse = mock(SearchResponse.class);
        SearchHits searchHits = mock(SearchHits.class);
        when(searchResponse.getHits()).thenReturn(searchHits);
        doAnswer(invocation -> {
            searchHits.forEach((Consumer<SearchHit>) invocation.getArgument(0));
            return null;
        }).when(searchHits).forEach(any());
        when(esUtil.search(anyString(), any())).thenReturn(searchResponse);

        // When
        R<Map<String, Object>> result = controller.getWorkStatus();

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(esUtil, times(2)).search(anyString(), any());
    }
    */

    /*
    @Test
    void testGetWorkStatusWithCalculation() {
        // Given
        String startTime = "2025-09-01";
        String endTime = "2025-09-02";
        List<Long> ids = new ArrayList<>();
        when(extruderDataMapper.listIdsBydate(any(LocalDate.class))).thenReturn(ids);
        
        SearchResponse searchResponse = mock(SearchResponse.class);
        SearchHit[] searchHits = new SearchHit[0];
        SearchHits searchHitsMock = mock(SearchHits.class);
        when(searchResponse.getHits()).thenReturn(searchHitsMock);
        when(searchHitsMock.getHits()).thenReturn(searchHits);
        when(esUtil.search(anyString(), any(), any())).thenReturn(searchResponse);
        when(esUtil.scroll(any())).thenReturn(searchResponse);

        // When
        R<Map<String, Object>> result = controller.getWorkStatus(startTime, endTime);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        verify(extruderDataMapper, atLeastOnce()).listIdsBydate(any(LocalDate.class));
        verify(esUtil, atLeastOnce()).search(anyString(), any(), any());
    }
    */

    @Test
    void testYesterdayHandData() {
        // Given
        List<SearchResponse> serchList = new ArrayList<>();

        // When
        int result = controller.yesterdayHandData(serchList);

        // Then
        assertTrue(result >= 0);
    }

    @Test
    void testYesterdayHandDataMethod() {
        // Given
        ExtruderData ed = new ExtruderData();
        Map<String, Object> hitMap = new HashMap<>();
        hitMap.put("Line_in_prod", "1");
        hitMap.put("DateTime", "20250901000000");
        hitMap.put("pcode", "PCODE123");

        // When
        ExtruderData result = controller.yesterdayHandData(ed, hitMap);

        // Then
        assertNotNull(result);
        assertEquals("1", result.getLineInProd());
        assertNotNull(result.getStartTime());
        assertEquals("PCODE123", result.getPcode());
    }
}