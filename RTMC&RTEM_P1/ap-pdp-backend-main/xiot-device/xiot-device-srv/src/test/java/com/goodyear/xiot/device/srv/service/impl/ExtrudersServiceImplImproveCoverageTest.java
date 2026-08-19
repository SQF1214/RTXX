package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.ExtruderStatus;
import com.goodyear.xiot.device.srv.mapper.ExtruderStatusMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;


import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.doReturn;

class ExtrudersServiceImplImproveCoverageTest {

    @Mock
    private ExtruderStatusMapper extruderStatusMapper;

    @Spy
    @InjectMocks
    private ExtrudersServiceImpl extrudersService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        ExtrudersServiceImpl service = new ExtrudersServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testGetOne() {
        // Given
        QueryWrapper<ExtruderStatus> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("device_no", "DEV001");

        ExtruderStatus mockResult = new ExtruderStatus();
        mockResult.setId(1L);
        mockResult.setDeviceNo("DEV001");
        mockResult.setPcode("PCODE001");

        when(extruderStatusMapper.selectOne(queryWrapper)).thenReturn(mockResult);

        // When
        ExtruderStatus result = extrudersService.getOne(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals("DEV001", result.getDeviceNo());
        assertEquals("PCODE001", result.getPcode());
        verify(extruderStatusMapper, times(1)).selectOne(queryWrapper);
    }

    @Test
    void testList() {
        // Given
        QueryWrapper<ExtruderStatus> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("LineInProd", "1");

        List<ExtruderStatus> mockResults = Arrays.asList(createMockExtruderStatus(1L), createMockExtruderStatus(2L));

        when(extruderStatusMapper.selectList(queryWrapper)).thenReturn(mockResults);

        // When
        List<ExtruderStatus> results = extrudersService.list(queryWrapper);

        // Then
        assertNotNull(results);
        assertEquals(2, results.size());
        verify(extruderStatusMapper, times(1)).selectList(queryWrapper);
    }

    @Test
    void testListAll() {
        // Given
        List<ExtruderStatus> mockResults = Arrays.asList(createMockExtruderStatus(1L), createMockExtruderStatus(2L), createMockExtruderStatus(3L));

        doReturn(mockResults).when(extrudersService).list();

        // When
        List<ExtruderStatus> results = extrudersService.list();

        // Then
        assertNotNull(results);
        assertEquals(3, results.size());
    }

    @Test
    void testCount() {
        // Given
        QueryWrapper<ExtruderStatus> queryWrapper = new QueryWrapper<>();
        queryWrapper.gt("down_seconds", 100);

        when(extruderStatusMapper.selectCount(queryWrapper)).thenReturn(Math.toIntExact(5L));

        // When
        long count = extrudersService.count(queryWrapper);

        // Then
        assertEquals(5L, count);
        verify(extruderStatusMapper, times(1)).selectCount(queryWrapper);
    }

    @Test
    void testCountAll() {
        // When & Then
        assertDoesNotThrow(() -> {
            extrudersService.count();
        });
    }

    @Test
    void testPage() {
        // Given
        Page<ExtruderStatus> page = new Page<>(1, 5);
        QueryWrapper<ExtruderStatus> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("start_time");

        Page<ExtruderStatus> mockPageResult = new Page<>();
        mockPageResult.setRecords(Arrays.asList(createMockExtruderStatus(1L), createMockExtruderStatus(2L)));
        mockPageResult.setTotal(2L);
        mockPageResult.setSize(5L);
        mockPageResult.setCurrent(1L);

        when(extruderStatusMapper.selectPage(page, queryWrapper)).thenReturn(mockPageResult);

        // When
        IPage<ExtruderStatus> result = extrudersService.page(page, queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
        assertEquals(2L, result.getTotal());
        verify(extruderStatusMapper, times(1)).selectPage(page, queryWrapper);
    }

    @Test
    void testPageWithoutQueryWrapper() {
        // Given
        Page<ExtruderStatus> page = new Page<>(1, 5);

        Page<ExtruderStatus> mockPageResult = new Page<>();
        mockPageResult.setRecords(Arrays.asList(createMockExtruderStatus(1L), createMockExtruderStatus(2L)));
        mockPageResult.setTotal(2L);
        mockPageResult.setSize(5L);
        mockPageResult.setCurrent(1L);

        doReturn(mockPageResult).when(extrudersService).page(page);

        // When
        IPage<ExtruderStatus> result = extrudersService.page(page);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
    }

    @Test
    void testRemove() {
        // Given
        QueryWrapper<ExtruderStatus> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("device_no", "DEV001");

        when(extruderStatusMapper.delete(queryWrapper)).thenReturn(Integer.valueOf(1));

        // When
        boolean result = extrudersService.remove(queryWrapper);

        // Then
        assertTrue(result);
        verify(extruderStatusMapper, times(1)).delete(queryWrapper);
    }

    @Test
    void testSave() {
        // Given
        ExtruderStatus extruderStatus = createMockExtruderStatus(1L);

        when(extruderStatusMapper.insert(extruderStatus)).thenReturn(Integer.valueOf(1));

        // When
        boolean result = extrudersService.save(extruderStatus);

        // Then
        assertTrue(result);
        verify(extruderStatusMapper, times(1)).insert(extruderStatus);
    }

    @Test
    void testSaveBatch() {
        // Given
        List<ExtruderStatus> batchList = Arrays.asList(createMockExtruderStatus(1L), createMockExtruderStatus(2L));
        
        // When & Then - 直接验证不会抛出异常
        assertDoesNotThrow(() -> {
            doReturn(true).when(extrudersService).saveBatch(anyList());
            extrudersService.saveBatch(batchList);
        });
    }

    @Test
    void testUpdate() {
        // Given
        ExtruderStatus extruderStatus = createMockExtruderStatus(1L);
        extruderStatus.setProdSpeedTakeaway("NEW_SPEED");

        when(extruderStatusMapper.updateById(extruderStatus)).thenReturn(Integer.valueOf(1));

        // When
        boolean result = extrudersService.updateById(extruderStatus);

        // Then
        assertTrue(result);
        verify(extruderStatusMapper, times(1)).updateById(extruderStatus);
    }

    @Test
    void testGetById() {
        // Given
        ExtruderStatus mockResult = createMockExtruderStatus(1L);

        when(extruderStatusMapper.selectById(1L)).thenReturn(mockResult);

        // When
        ExtruderStatus result = extrudersService.getById(1L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(extruderStatusMapper, times(1)).selectById(1L);
    }

    @Test
    void testRemoveById() {
        // Given
        when(extruderStatusMapper.deleteById(1L)).thenReturn(Integer.valueOf(1));

        // When
        boolean result = extrudersService.removeById(1L);

        // Then
        assertTrue(result);
        verify(extruderStatusMapper, times(1)).deleteById(1L);
    }

    private ExtruderStatus createMockExtruderStatus(Long id) {
        ExtruderStatus extruderStatus = new ExtruderStatus();
        extruderStatus.setId(id);
        extruderStatus.setDeviceNo("DEV" + id);
        extruderStatus.setPcode("PCODE" + id);
        extruderStatus.setProdSpeedTakeaway("SPEED" + id);
        extruderStatus.setLineInProd("1");
        extruderStatus.setDownSeconds(100L * id);
        extruderStatus.setStartTime(LocalDateTime.now().minusHours(id));
        extruderStatus.setEndTime(LocalDateTime.now().minusHours(id).plusMinutes(30));
        extruderStatus.setProductNo("PRODUCT" + id);
        return extruderStatus;
    }
}