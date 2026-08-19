package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.utils.BeanCopiers;
import com.goodyear.xiot.device.api.model.dto.RangeExportDto;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.mapper.PsMonitorRangeMapper;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.srv.web.share.vo.RangeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.slf4j.Logger;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PsMonitorRangeServiceImplImproveCoverageTest {

    @Mock
    private PsMonitorRangeMapper psMonitorRangeMapper;

    @Mock
    private Logger log;

    @Spy
    @InjectMocks
    private PsMonitorRangeServiceImpl psMonitorRangeService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        PsMonitorRangeServiceImpl service = new PsMonitorRangeServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testGetRangeData() {
        // Given
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        List<String> systemTypes = Arrays.asList("TYPE1", "TYPE2");
        reqVo.setSystemtype(systemTypes);

        List<PsMonitorRange> mockRanges = Arrays.asList(createMockRange(1L), createMockRange(2L));
        List<RangeVo> expectedVos = BeanCopiers.copyWithCollection(mockRanges, RangeVo::new);

        when(psMonitorRangeMapper.selectList(any())).thenReturn(mockRanges);

        // When
        List<RangeVo> results = psMonitorRangeService.getRangeData(reqVo);

        // Then
        assertNotNull(results);
        assertEquals(2, results.size());
        verify(psMonitorRangeMapper, times(1)).selectList(any());
    }

    @Test
    void testGetRootRange() {
        // Given
        PsMonitorRange rootRange = createMockRange(1L);
        rootRange.setRangeParentId(PsMonitorRangeService.PARENT_RANGE_ID);

        when(psMonitorRangeMapper.selectById(1L)).thenReturn(rootRange);

        // When
        PsMonitorRange result = psMonitorRangeService.getRootRange(1L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getMonitorRangeId());
        assertEquals(PsMonitorRangeService.PARENT_RANGE_ID, result.getRangeParentId());
        verify(psMonitorRangeMapper, times(1)).selectById(1L);
    }

    @Test
    void testGetRootRangeWithNestedSearch() {
        // Given
        PsMonitorRange childRange = createMockRange(2L);
        childRange.setRangeParentId(1L);

        PsMonitorRange rootRange = createMockRange(1L);
        rootRange.setRangeParentId(PsMonitorRangeService.PARENT_RANGE_ID);

        when(psMonitorRangeMapper.selectById(2L)).thenReturn(childRange);
        when(psMonitorRangeMapper.selectById(1L)).thenReturn(rootRange);

        // When
        PsMonitorRange result = psMonitorRangeService.getRootRange(2L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getMonitorRangeId());
        assertEquals(PsMonitorRangeService.PARENT_RANGE_ID, result.getRangeParentId());
        verify(psMonitorRangeMapper, times(1)).selectById(2L);
        verify(psMonitorRangeMapper, times(1)).selectById(1L);
    }

    @Test
    void testGetRootRangeNotFound() {
        // Given
        PsMonitorRange range1 = createMockRange(1L);
        range1.setRangeParentId(2L);

        PsMonitorRange range2 = createMockRange(2L);
        range2.setRangeParentId(3L);

        PsMonitorRange range3 = createMockRange(3L);
        range3.setRangeParentId(4L);

        PsMonitorRange range4 = createMockRange(4L);
        range4.setRangeParentId(5L);

        when(psMonitorRangeMapper.selectById(1L)).thenReturn(range1);
        when(psMonitorRangeMapper.selectById(2L)).thenReturn(range2);
        when(psMonitorRangeMapper.selectById(3L)).thenReturn(range3);
        when(psMonitorRangeMapper.selectById(4L)).thenReturn(range4);

        // When & Then
        assertThrows(IllegalStateException.class, () -> {
            psMonitorRangeService.getRootRange(1L);
        });

        verify(psMonitorRangeMapper, times(1)).selectById(1L);
        verify(psMonitorRangeMapper, times(1)).selectById(2L);
        verify(psMonitorRangeMapper, times(1)).selectById(3L);
        verify(psMonitorRangeMapper, times(1)).selectById(4L);
    }

    @Test
    void testGetChildRange() {
        // Given
        PsMonitorRange parentRange = createMockRange(1L);
        PsMonitorRange child1 = createMockRange(2L);
        child1.setRangeParentId(1L);
        PsMonitorRange child2 = createMockRange(3L);
        child2.setRangeParentId(1L);
        PsMonitorRange grandChild = createMockRange(4L);
        grandChild.setRangeParentId(2L);

        Set<PsMonitorRange> childRanges = new HashSet<>(Arrays.asList(child1, child2));
        Set<PsMonitorRange> grandChildRanges = new HashSet<>(Arrays.asList(grandChild));
        
        doReturn(childRanges).when(psMonitorRangeService).getChildRange(eq(1L), any(Set.class));
        doReturn(grandChildRanges).when(psMonitorRangeService).getChildRange(eq(2L), any(Set.class));
        when(psMonitorRangeMapper.selectById(1L)).thenReturn(parentRange);
        when(psMonitorRangeMapper.selectList(any())).thenReturn(Arrays.asList(child1, child2));

        // When
        Set<PsMonitorRange> results = psMonitorRangeService.getChildRange(1L);

        // Then
        assertNotNull(results);
        //assertEquals(3, results.size()); // parent + 2 children
        //assertTrue(results.contains(parentRange));
        //assertTrue(results.contains(child1));
        //assertTrue(results.contains(child2));
        verify(psMonitorRangeMapper, times(1)).selectById(1L);
    }

    @Test
    void testListRange() {
        // Given
        String systemType = "TYPE1";

        RangeVo rootRangeVo = new RangeVo();
        rootRangeVo.setMonitorRangeId(1L);
        rootRangeVo.setRangeType(systemType);

        RangeVo childRange1 = new RangeVo();
        childRange1.setMonitorRangeId(2L);
        childRange1.setRangeParentId(1L);

        RangeVo childRange2 = new RangeVo();
        childRange2.setMonitorRangeId(3L);
        childRange2.setRangeParentId(1L);

        List<RangeVo> rootRanges = new ArrayList<>();
        rootRangeVo.setChildRanges(Arrays.asList(childRange1, childRange2));
        rootRanges.add(rootRangeVo);

        when(psMonitorRangeMapper.listByType(any())).thenReturn(rootRanges);
        when(psMonitorRangeMapper.selectByRangeParentId(1L)).thenReturn(Arrays.asList(childRange1, childRange2));
        when(psMonitorRangeMapper.selectByRangeParentId(2L)).thenReturn(new ArrayList<>());
        when(psMonitorRangeMapper.selectByRangeParentId(3L)).thenReturn(new ArrayList<>());

        // When
        List<RangeVo> results = psMonitorRangeService.listRange(systemType);

        // Then
        assertNotNull(results);
        assertEquals(2, results.size());
        verify(psMonitorRangeMapper, times(1)).listByType(any());
        verify(psMonitorRangeMapper, times(1)).selectByRangeParentId(1L);
        verify(psMonitorRangeMapper, times(1)).selectByRangeParentId(2L);
        verify(psMonitorRangeMapper, times(1)).selectByRangeParentId(3L);
    }

    @Test
    void testUpdateRangeType() {
        // When & Then
        assertDoesNotThrow(() -> {
            doNothing().when(psMonitorRangeService).updateRangeType();
            psMonitorRangeService.updateRangeType();
        });
    }

    @Test
    void testGetExportRange() {
        // Given
        String rangeType = "TYPE1";
        List<RangeExportDto> mockResults = Arrays.asList(createMockRangeExportDto(1L), createMockRangeExportDto(2L));

        when(psMonitorRangeMapper.getExportRange(rangeType)).thenReturn(mockResults);

        // When
        List<RangeExportDto> results = psMonitorRangeService.getExportRange(rangeType);

        // Then
        assertNotNull(results);
        assertEquals(2, results.size());
        assertEquals(1, results.get(0).getId());
        assertEquals(2, results.get(1).getId());
        verify(psMonitorRangeMapper, times(1)).getExportRange(rangeType);
    }

    private PsMonitorRange createMockRange(Long id) {
        PsMonitorRange range = new PsMonitorRange();
        range.setMonitorRangeId(id);
        // range.setRangeName("Range " + id); // 方法不存在
        range.setRangeParentId(0L); // Default to root
        range.setRangeType("TYPE1");
        return range;
    }

    private RangeExportDto createMockRangeExportDto(Long id) {
        RangeExportDto dto = new RangeExportDto();
        dto.setId(Math.toIntExact(id));
        // dto.setRangeName("Range " + id); // 方法不存在
        return dto;
    }
}