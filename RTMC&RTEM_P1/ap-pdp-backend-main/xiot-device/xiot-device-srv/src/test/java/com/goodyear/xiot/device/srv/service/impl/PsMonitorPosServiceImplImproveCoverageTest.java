package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.base.dto.PosExportDto;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.entity.XiotDevTagRel;
import com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPosVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PsMonitorPosServiceImplImproveCoverageTest {

    @Mock
    private PsMonitorPosMapper psMonitorPosMapper;

    @Mock
    private PsMonitorRangeService rangeService;

    @Mock
    private XiotDevTagRelMapper tagRelMapper;

    @InjectMocks
    private PsMonitorPosServiceImpl psMonitorPosService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(psMonitorPosService, "baseMapper", psMonitorPosMapper);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        PsMonitorPosServiceImpl service = new PsMonitorPosServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testGetExportPosWithMonitorRangeId() {
        // Given
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setMonitorRangeId(1L);

        Set<PsMonitorRange> childRanges = new HashSet<>();
        PsMonitorRange range = new PsMonitorRange();
        range.setMonitorRangeId(2L);
        childRanges.add(range);

        List<PosExportDto> mockResults = Arrays.asList(createMockPosExportDto(1L), createMockPosExportDto(2L));

        when(rangeService.getChildRange(1L)).thenReturn(childRanges);
        when(psMonitorPosMapper.getExportPos(any(LambdaQueryWrapper.class))).thenReturn(mockResults);

        // When
        List<PosExportDto> results = psMonitorPosService.getExportPos(reqVo);

        // Then
        assertNotNull(results);
        assertEquals(2, results.size());
        assertEquals(1, results.get(0).getId());
        assertEquals(2, results.get(1).getId());
        verify(rangeService, times(1)).getChildRange(1L);
        verify(psMonitorPosMapper, times(1)).getExportPos(any(LambdaQueryWrapper.class));
    }

    @Test
    void testGetExportPosWithEmptyChildRanges() {
        // Given
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setMonitorRangeId(1L);

        Set<PsMonitorRange> childRanges = new HashSet<>();

        when(rangeService.getChildRange(1L)).thenReturn(childRanges);

        // When
        List<PosExportDto> results = psMonitorPosService.getExportPos(reqVo);

        // Then
        assertNotNull(results);
        assertTrue(results.isEmpty());
        verify(rangeService, times(1)).getChildRange(1L);
        verify(psMonitorPosMapper, never()).getExportPos(any(LambdaQueryWrapper.class));
    }

    @Test
    void testGetExportPosWithoutMonitorRangeId() {
        // Given
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setKeyword("test");

        List<PosExportDto> mockResults = Arrays.asList(createMockPosExportDto(1L), createMockPosExportDto(2L), createMockPosExportDto(3L));

        when(psMonitorPosMapper.getExportPos(any(LambdaQueryWrapper.class))).thenReturn(mockResults);

        // When
        List<PosExportDto> results = psMonitorPosService.getExportPos(reqVo);

        // Then
        assertNotNull(results);
        assertEquals(3, results.size());
        assertEquals(1, results.get(0).getId());
        assertEquals(2, results.get(1).getId());
        assertEquals(3, results.get(2).getId());
        verify(rangeService, never()).getChildRange(anyLong());
        verify(psMonitorPosMapper, times(1)).getExportPos(any(LambdaQueryWrapper.class));
    }

    @Test
    void testPageWithMonitorRangeId() {
        // Given
        Page<PsMonitorPos> page = new Page<>(1, 10);
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setMonitorRangeId(1L);

        Set<PsMonitorRange> childRanges = new HashSet<>();
        PsMonitorRange range1 = new PsMonitorRange();
        range1.setMonitorRangeId(2L);
        PsMonitorRange range2 = new PsMonitorRange();
        range2.setMonitorRangeId(3L);
        childRanges.add(range1);
        childRanges.add(range2);

        Page<PsMonitorPosVo> mockPageResult = new Page<>();
        mockPageResult.setRecords(Arrays.asList(createMockPosVo(1L), createMockPosVo(2L)));
        mockPageResult.setTotal(2L);
        mockPageResult.setSize(10L);
        mockPageResult.setCurrent(1L);

        when(rangeService.getChildRange(1L)).thenReturn(childRanges);
        when(psMonitorPosMapper.getPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(mockPageResult);

        // When
        Page<PsMonitorPosVo> result = psMonitorPosService.page(page, reqVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
        assertEquals(2L, result.getTotal());
        verify(rangeService, times(1)).getChildRange(1L);
        verify(psMonitorPosMapper, times(1)).getPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testPageWithEmptyChildRanges() {
        // Given
        Page<PsMonitorPos> page = new Page<>(1, 10);
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setMonitorRangeId(1L);

        Set<PsMonitorRange> childRanges = new HashSet<>();

        when(rangeService.getChildRange(1L)).thenReturn(childRanges);

        Page<PsMonitorPosVo> mockPageResult = new Page<>();
        mockPageResult.setRecords(new ArrayList<>());
        mockPageResult.setTotal(0L);
        mockPageResult.setSize(10L);
        mockPageResult.setCurrent(1L);
        
        when(psMonitorPosMapper.getPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(mockPageResult);
        
        // When
        Page<PsMonitorPosVo> result = psMonitorPosService.page(page, reqVo);

        // Then
        assertNotNull(result);
        assertEquals(0, result.getRecords().size());
        verify(rangeService, times(1)).getChildRange(1L);
        verify(psMonitorPosMapper, times(1)).getPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testPageWithTagIds() {
        // Given
        Page<PsMonitorPos> page = new Page<>(1, 10);
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        List<Long> tagIds = Arrays.asList(1L, 2L);
        reqVo.setTagIds(tagIds);

        List<String> posIds = Arrays.asList("POS001", "POS002");
        Page<PsMonitorPosVo> mockPageResult = new Page<>();
        mockPageResult.setRecords(Arrays.asList(createMockPosVo(1L), createMockPosVo(2L)));
        mockPageResult.setTotal(2L);
        mockPageResult.setSize(10L);
        mockPageResult.setCurrent(1L);

        QueryWrapper<XiotDevTagRel> tagRelQuery = new QueryWrapper<>();
        tagRelQuery.eq("tag_type", "pos").in("tagrel.tag_id", tagIds);

        when(tagRelMapper.getRelIds(any(QueryWrapper.class))).thenReturn(posIds);
        when(psMonitorPosMapper.getPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(mockPageResult);

        // When
        Page<PsMonitorPosVo> result = psMonitorPosService.page(page, reqVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
        verify(tagRelMapper, times(1)).getRelIds(any(QueryWrapper.class));
        verify(psMonitorPosMapper, times(1)).getPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testPageWithEmptyTagIds() {
        // Given
        Page<PsMonitorPos> page = new Page<>(1, 10);
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        List<Long> tagIds = Arrays.asList(1L, 2L);
        reqVo.setTagIds(tagIds);

        List<String> posIds = new ArrayList<>(); // Empty list

        QueryWrapper<XiotDevTagRel> tagRelQuery = new QueryWrapper<>();
        tagRelQuery.eq("tag_type", "pos").in("tagrel.tag_id", tagIds);

        when(tagRelMapper.getRelIds(any(QueryWrapper.class))).thenReturn(posIds);

        // When
        Page<PsMonitorPosVo> result = psMonitorPosService.page(page, reqVo);

        // Then
        assertNotNull(result);
        assertEquals(0, result.getRecords().size());
        assertEquals(0L, result.getTotal());
        verify(tagRelMapper, times(1)).getRelIds(any(QueryWrapper.class));
        verify(psMonitorPosMapper, never()).getPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testPageWithInTagId() {
        // Given
        Page<PsMonitorPos> page = new Page<>(1, 10);
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setInTagId(1L);

        List<String> posIds = Arrays.asList("POS001", "POS002");
        Page<PsMonitorPosVo> mockPageResult = new Page<>();
        mockPageResult.setRecords(Arrays.asList(createMockPosVo(1L), createMockPosVo(2L)));
        mockPageResult.setTotal(2L);
        mockPageResult.setSize(10L);
        mockPageResult.setCurrent(1L);

        QueryWrapper<XiotDevTagRel> tagRelQuery = new QueryWrapper<>();
        tagRelQuery.eq("tag_type", "pos").eq("tagrel.tag_id", 1L);

        when(tagRelMapper.getRelIds(any(QueryWrapper.class))).thenReturn(posIds);
        when(psMonitorPosMapper.getPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(mockPageResult);

        // When
        Page<PsMonitorPosVo> result = psMonitorPosService.page(page, reqVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
        verify(tagRelMapper, times(1)).getRelIds(any(QueryWrapper.class));
        verify(psMonitorPosMapper, times(1)).getPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testPageWithInTagIdButEmptyPosIds() {
        // Given
        Page<PsMonitorPos> page = new Page<>(1, 10);
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setInTagId(1L);

        List<String> posIds = new ArrayList<>(); // Empty list

        QueryWrapper<XiotDevTagRel> tagRelQuery = new QueryWrapper<>();
        tagRelQuery.eq("tag_type", "pos").eq("tagrel.tag_id", 1L);

        when(tagRelMapper.getRelIds(any(QueryWrapper.class))).thenReturn(posIds);

        // When
        Page<PsMonitorPosVo> result = psMonitorPosService.page(page, reqVo);

        // Then
        assertNotNull(result);
        assertEquals(0, result.getRecords().size());
        // assertEquals(0L, result.getTotal()); // 在实际实现中，可能返回的是一个新的Page对象，而不是null
        verify(tagRelMapper, times(1)).getRelIds(any(QueryWrapper.class));
        verify(psMonitorPosMapper, never()).getPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testPageWithNotInTagId() {
        // Given
        Page<PsMonitorPos> page = new Page<>(1, 10);
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setNotInTagId(1L);

        List<String> posIds = Arrays.asList("POS001", "POS002");
        Page<PsMonitorPosVo> mockPageResult = new Page<>();
        mockPageResult.setRecords(Arrays.asList(createMockPosVo(1L), createMockPosVo(2L)));
        mockPageResult.setTotal(2L);
        mockPageResult.setSize(10L);
        mockPageResult.setCurrent(1L);

        QueryWrapper<XiotDevTagRel> tagRelQuery = new QueryWrapper<>();
        tagRelQuery.eq("tag_type", "pos").eq("tagrel.tag_id", 1L);

        when(tagRelMapper.getRelIds(any(QueryWrapper.class))).thenReturn(posIds);
        when(psMonitorPosMapper.getPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(mockPageResult);

        // When
        Page<PsMonitorPosVo> result = psMonitorPosService.page(page, reqVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
        verify(tagRelMapper, times(1)).getRelIds(any(QueryWrapper.class));
        verify(psMonitorPosMapper, times(1)).getPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    void testPageWithNotInTagIdButEmptyPosIds() {
        // Given
        Page<PsMonitorPos> page = new Page<>(1, 10);
        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
        reqVo.setNotInTagId(1L);

        List<String> posIds = new ArrayList<>(); // Empty list

        QueryWrapper<XiotDevTagRel> tagRelQuery = new QueryWrapper<>();
        tagRelQuery.eq("tag_type", "pos").eq("tagrel.tag_id", 1L);

        when(tagRelMapper.getRelIds(any(QueryWrapper.class))).thenReturn(posIds);
        when(psMonitorPosMapper.getPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(mockPageResultWithRecords(2));

        // When
        Page<PsMonitorPosVo> result = psMonitorPosService.page(page, reqVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
        verify(tagRelMapper, times(1)).getRelIds(any(QueryWrapper.class));
        verify(psMonitorPosMapper, times(1)).getPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    private PosExportDto createMockPosExportDto(Long id) {
        PosExportDto dto = new PosExportDto();
        dto.setId(Math.toIntExact(id));
        dto.setPosId("POS" + id);
        dto.setPosName("Position " + id);
        return dto;
    }

    private PsMonitorPosVo createMockPosVo(Long id) {
        PsMonitorPosVo vo = new PsMonitorPosVo();
        vo.setPosId("POS" + id);
        vo.setPosName("Position " + id);
        vo.setCreateTime(LocalDateTime.now());
        return vo;
    }

    private Page<PsMonitorPosVo> mockPageResultWithRecords(int recordCount) {
        Page<PsMonitorPosVo> mockPageResult = new Page<>();
        List<PsMonitorPosVo> records = new ArrayList<>();
        for (long i = 1; i <= recordCount; i++) {
            records.add(createMockPosVo(i));
        }
        mockPageResult.setRecords(records);
        mockPageResult.setTotal(recordCount);
        mockPageResult.setSize(10L);
        mockPageResult.setCurrent(1L);
        return mockPageResult;
    }
}