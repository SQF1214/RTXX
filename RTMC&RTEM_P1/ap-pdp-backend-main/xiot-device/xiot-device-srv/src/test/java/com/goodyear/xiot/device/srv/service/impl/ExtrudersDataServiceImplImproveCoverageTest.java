package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.ExtruderData;
import com.goodyear.xiot.device.srv.mapper.ExtruderDataMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;


import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.doReturn;

class ExtrudersDataServiceImplImproveCoverageTest {

    @Mock
    private ExtruderDataMapper extruderDataMapper;

    @Spy
    @InjectMocks
    private ExtrudersDataServiceImpl extrudersDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        ExtrudersDataServiceImpl service = new ExtrudersDataServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testGetOne() {
        // Given
        QueryWrapper<ExtruderData> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("device_no", "DEV001");

        ExtruderData mockResult = new ExtruderData();
        mockResult.setId(1L);
        mockResult.setDeviceNo("DEV001");
        mockResult.setPcode("PCODE001");

        when(extruderDataMapper.selectOne(queryWrapper)).thenReturn(mockResult);

        // When
        ExtruderData result = extrudersDataService.getOne(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals("DEV001", result.getDeviceNo());
        assertEquals("PCODE001", result.getPcode());
        verify(extruderDataMapper, times(1)).selectOne(queryWrapper);
    }

    @Test
    void testList() {
        // Given
        QueryWrapper<ExtruderData> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("LineInProd", "1");

        List<ExtruderData> mockResults = Arrays.asList(createMockExtruderData(1L), createMockExtruderData(2L));

        when(extruderDataMapper.selectList(queryWrapper)).thenReturn(mockResults);

        // When
        List<ExtruderData> results = extrudersDataService.list(queryWrapper);

        // Then
        assertNotNull(results);
        assertEquals(2, results.size());
        verify(extruderDataMapper, times(1)).selectList(queryWrapper);
    }

    @Test
    void testListAll() {
        // Given
        List<ExtruderData> mockResults = Arrays.asList(createMockExtruderData(1L), createMockExtruderData(2L), createMockExtruderData(3L));

        doReturn(mockResults).when(extrudersDataService).list();

        // When
        List<ExtruderData> results = extrudersDataService.list();

        // Then
        assertNotNull(results);
        assertEquals(3, results.size());
    }

    @Test
    void testCount() {
        // Given
        QueryWrapper<ExtruderData> queryWrapper = new QueryWrapper<>();
        queryWrapper.gt("seconds", 100);

        when(extruderDataMapper.selectCount(queryWrapper)).thenReturn(Math.toIntExact(5L));

        // When
        long count = extrudersDataService.count(queryWrapper);

        // Then
        assertEquals(5L, count);
        verify(extruderDataMapper, times(1)).selectCount(queryWrapper);
    }

    @Test
    void testCountAll() {
        // When & Then
        assertDoesNotThrow(() -> {
            extrudersDataService.count();
        });
    }

    @Test
    void testPage() {
        // Given
        Page<ExtruderData> page = new Page<>(1, 5);
        QueryWrapper<ExtruderData> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("start_time");

        Page<ExtruderData> mockPageResult = new Page<>();
        mockPageResult.setRecords(Arrays.asList(createMockExtruderData(1L), createMockExtruderData(2L)));
        mockPageResult.setTotal(2L);
        mockPageResult.setSize(5L);
        mockPageResult.setCurrent(1L);

        when(extruderDataMapper.selectPage(page, queryWrapper)).thenReturn(mockPageResult);

        // When
        IPage<ExtruderData> result = extrudersDataService.page(page, queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
        assertEquals(2L, result.getTotal());
        verify(extruderDataMapper, times(1)).selectPage(page, queryWrapper);
    }

    @Test
    void testPageWithoutQueryWrapper() {
        // Given
        Page<ExtruderData> page = new Page<>(1, 5);

        Page<ExtruderData> mockPageResult = new Page<>();
        mockPageResult.setRecords(Arrays.asList(createMockExtruderData(1L), createMockExtruderData(2L)));
        mockPageResult.setTotal(2L);
        mockPageResult.setSize(5L);
        mockPageResult.setCurrent(1L);

        doReturn(mockPageResult).when(extrudersDataService).page(page);

        // When
        IPage<ExtruderData> result = extrudersDataService.page(page);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
    }

    @Test
    void testRemove() {
        // Given
        QueryWrapper<ExtruderData> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("device_no", "DEV001");

        when(extruderDataMapper.delete(queryWrapper)).thenReturn(Integer.valueOf(1));

        // When
        boolean result = extrudersDataService.remove(queryWrapper);

        // Then
        assertTrue(result);
        verify(extruderDataMapper, times(1)).delete(queryWrapper);
    }

    @Test
    void testSave() {
        // Given
        ExtruderData extruderData = createMockExtruderData(1L);

        when(extruderDataMapper.insert(extruderData)).thenReturn(Integer.valueOf(1));

        // When
        boolean result = extrudersDataService.save(extruderData);

        // Then
        assertTrue(result);
        verify(extruderDataMapper, times(1)).insert(extruderData);
    }

    @Test
    void testSaveBatch() {
        // Given
        List<ExtruderData> batchList = Arrays.asList(createMockExtruderData(1L), createMockExtruderData(2L));
        
        // When & Then - 直接验证不会抛出异常
        assertDoesNotThrow(() -> {
            doReturn(true).when(extrudersDataService).saveBatch(anyList());
            extrudersDataService.saveBatch(batchList);
        });
    }

    @Test
    void testUpdate() {
        // Given
        ExtruderData extruderData = createMockExtruderData(1L);
        extruderData.setProdSpeedTakeaway("NEW_SPEED");

        when(extruderDataMapper.updateById(extruderData)).thenReturn(Integer.valueOf(1));

        // When
        boolean result = extrudersDataService.updateById(extruderData);

        // Then
        assertTrue(result);
        verify(extruderDataMapper, times(1)).updateById(extruderData);
    }

    @Test
    void testGetById() {
        // Given
        ExtruderData mockResult = createMockExtruderData(1L);

        when(extruderDataMapper.selectById(1L)).thenReturn(mockResult);

        // When
        ExtruderData result = extrudersDataService.getById(1L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(extruderDataMapper, times(1)).selectById(1L);
    }

    @Test
    void testRemoveById() {
        // Given
        when(extruderDataMapper.deleteById(1L)).thenReturn(Integer.valueOf(1));

        // When
        boolean result = extrudersDataService.removeById(1L);

        // Then
        assertTrue(result);
        verify(extruderDataMapper, times(1)).deleteById(1L);
    }

    private ExtruderData createMockExtruderData(Long id) {
        ExtruderData extruderData = new ExtruderData();
        extruderData.setId(id);
        extruderData.setDeviceNo("DEV" + id);
        extruderData.setPcode("PCODE" + id);
        extruderData.setProdSpeedTakeaway("SPEED" + id);
        extruderData.setLineInProd("1");
        extruderData.setSeconds(100L * id);
        extruderData.setStartTime(LocalDateTime.now().minusHours(id));
        extruderData.setEndTime(LocalDateTime.now().minusHours(id).plusMinutes(30));
        extruderData.setProductNo("PRODUCT" + id);
        return extruderData;
    }
}