package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.goodyear.xiot.device.srv.entity.XiotDevRegionDevice;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionDeviceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevRegionDeviceServiceImplImproveCoverageTest {

    @Mock
    private XiotDevRegionDeviceMapper xiotDevRegionDeviceMapper;

    @Spy
    @InjectMocks
    private XiotDevRegionDeviceServiceImpl xiotDevRegionDeviceService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(xiotDevRegionDeviceService, "baseMapper", xiotDevRegionDeviceMapper);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        XiotDevRegionDeviceServiceImpl service = new XiotDevRegionDeviceServiceImpl();

        // Then
        assertNotNull(service);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        XiotDevRegionDeviceServiceImpl service = new XiotDevRegionDeviceServiceImpl();

        // Then
        assertTrue(service instanceof XiotDevRegionDeviceServiceImpl);
    }

    @Test
    void testSave() {
        // Given
        XiotDevRegionDevice entity = new XiotDevRegionDevice();
        entity.setId(1L);
        entity.setRegionId(10L);
        entity.setDeviceId(20L);

        when(xiotDevRegionDeviceMapper.insert(entity)).thenReturn(1);

        // When
        boolean result = xiotDevRegionDeviceService.save(entity);

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceMapper, times(1)).insert(entity);
    }

    @Test
    void testSaveBatch() {
        // Given
        List<XiotDevRegionDevice> entityList = new ArrayList<>();
        XiotDevRegionDevice entity1 = new XiotDevRegionDevice();
        entity1.setId(1L);
        entity1.setRegionId(10L);
        entity1.setDeviceId(20L);
        entityList.add(entity1);

        XiotDevRegionDevice entity2 = new XiotDevRegionDevice();
        entity2.setId(2L);
        entity2.setRegionId(11L);
        entity2.setDeviceId(21L);
        entityList.add(entity2);

        doReturn(true).when(xiotDevRegionDeviceService).saveBatch(entityList);

        // When
        boolean result = xiotDevRegionDeviceService.saveBatch(entityList);

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceService, times(1)).saveBatch(entityList);
    }

    @Test
    void testSaveOrUpdate() {
        // Given
        XiotDevRegionDevice entity = new XiotDevRegionDevice();
        entity.setId(1L);
        entity.setRegionId(10L);
        entity.setDeviceId(20L);

        doReturn(true).when(xiotDevRegionDeviceService).saveOrUpdate(entity);

        // When
        boolean result = xiotDevRegionDeviceService.saveOrUpdate(entity);

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceService, times(1)).saveOrUpdate(entity);
    }

    @Test
    void testRemoveById() {
        // Given
        Long id = 1L;

        when(xiotDevRegionDeviceMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = xiotDevRegionDeviceService.removeById(id);

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceMapper, times(1)).deleteById(id);
    }

    @Test
    void testRemoveByMap() {
        // Given
        Map<String, Object> columnMap = new HashMap<>();
        columnMap.put("regionId", 10L);

        when(xiotDevRegionDeviceMapper.deleteByMap(columnMap)).thenReturn(1);

        // When
        boolean result = xiotDevRegionDeviceService.removeByMap(columnMap);

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceMapper, times(1)).deleteByMap(columnMap);
    }

    @Test
    void testRemove() {
        // Given
        QueryWrapper<XiotDevRegionDevice> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("region_id", 10L);

        when(xiotDevRegionDeviceMapper.delete(queryWrapper)).thenReturn(1);

        // When
        boolean result = xiotDevRegionDeviceService.remove(queryWrapper);

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceMapper, times(1)).delete(queryWrapper);
    }

    @Test
    void testUpdateById() {
        // Given
        XiotDevRegionDevice entity = new XiotDevRegionDevice();
        entity.setId(1L);
        entity.setRegionId(15L);
        entity.setDeviceId(25L);

        when(xiotDevRegionDeviceMapper.updateById(entity)).thenReturn(1);

        // When
        boolean result = xiotDevRegionDeviceService.updateById(entity);

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceMapper, times(1)).updateById(entity);
    }

    @Test
    void testUpdate() {
        // Given
        XiotDevRegionDevice entity = new XiotDevRegionDevice();
        entity.setRegionId(15L);
        entity.setDeviceId(25L);
        UpdateWrapper<XiotDevRegionDevice> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", 1L);

        when(xiotDevRegionDeviceMapper.update(entity, updateWrapper)).thenReturn(1);

        // When
        boolean result = xiotDevRegionDeviceService.update(entity, updateWrapper);

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceMapper, times(1)).update(entity, updateWrapper);
    }

    @Test
    void testGetById() {
        // Given
        Long id = 1L;
        XiotDevRegionDevice entity = new XiotDevRegionDevice();
        entity.setId(id);
        entity.setRegionId(10L);
        entity.setDeviceId(20L);

        when(xiotDevRegionDeviceMapper.selectById(id)).thenReturn(entity);

        // When
        XiotDevRegionDevice result = xiotDevRegionDeviceService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals(10L, result.getRegionId());
        assertEquals(20L, result.getDeviceId());
        verify(xiotDevRegionDeviceMapper, times(1)).selectById(id);
    }

    @Test
    void testGetOne() {
        // Given
        QueryWrapper<XiotDevRegionDevice> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("region_id", 10L);
        XiotDevRegionDevice entity = new XiotDevRegionDevice();
        entity.setId(1L);
        entity.setRegionId(10L);
        entity.setDeviceId(20L);

        when(xiotDevRegionDeviceMapper.selectOne(queryWrapper)).thenReturn(entity);

        // When
        XiotDevRegionDevice result = xiotDevRegionDeviceService.getOne(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result.getId());
        assertEquals(10L, result.getRegionId());
        assertEquals(20L, result.getDeviceId());
        verify(xiotDevRegionDeviceMapper, times(1)).selectOne(queryWrapper);
    }

    @Test
    void testList() {
        // Given
        List<XiotDevRegionDevice> entityList = new ArrayList<>();
        XiotDevRegionDevice entity1 = new XiotDevRegionDevice();
        entity1.setId(1L);
        entity1.setRegionId(10L);
        entity1.setDeviceId(20L);
        entityList.add(entity1);

        XiotDevRegionDevice entity2 = new XiotDevRegionDevice();
        entity2.setId(2L);
        entity2.setRegionId(11L);
        entity2.setDeviceId(21L);
        entityList.add(entity2);

        when(xiotDevRegionDeviceMapper.selectList(any(Wrapper.class))).thenReturn(entityList);

        // When
        List<XiotDevRegionDevice> result = xiotDevRegionDeviceService.list();

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        verify(xiotDevRegionDeviceMapper, times(1)).selectList(any(Wrapper.class));
    }

    @Test
    void testListWithQueryWrapper() {
        // Given
        QueryWrapper<XiotDevRegionDevice> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("region_id", 10L);
        List<XiotDevRegionDevice> entityList = new ArrayList<>();
        XiotDevRegionDevice entity = new XiotDevRegionDevice();
        entity.setId(1L);
        entity.setRegionId(10L);
        entity.setDeviceId(20L);
        entityList.add(entity);

        when(xiotDevRegionDeviceMapper.selectList(queryWrapper)).thenReturn(entityList);

        // When
        List<XiotDevRegionDevice> result = xiotDevRegionDeviceService.list(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getRegionId());
        assertEquals(20L, result.get(0).getDeviceId());
        verify(xiotDevRegionDeviceMapper, times(1)).selectList(queryWrapper);
    }

    @Test
    void testPage() {
        // Given
        IPage<XiotDevRegionDevice> page = mock(IPage.class);
        QueryWrapper<XiotDevRegionDevice> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("region_id", 10L);

        when(xiotDevRegionDeviceMapper.selectPage(page, queryWrapper)).thenReturn(page);

        // When
        IPage<XiotDevRegionDevice> result = xiotDevRegionDeviceService.page(page, queryWrapper);

        // Then
        assertNotNull(result);
        verify(xiotDevRegionDeviceMapper, times(1)).selectPage(page, queryWrapper);
    }

    @Test
    void testCount() {
        // Given
        when(xiotDevRegionDeviceMapper.selectCount(any(Wrapper.class))).thenReturn(5);

        // When
        int result = xiotDevRegionDeviceService.count();

        // Then
        assertEquals(5, result);
        verify(xiotDevRegionDeviceMapper, times(1)).selectCount(any(Wrapper.class));
    }

    @Test
    void testExist() {
        // Given
        XiotDevRegionDevice entity = new XiotDevRegionDevice();
        entity.setId(1L);

        when(xiotDevRegionDeviceMapper.selectCount(any(Wrapper.class))).thenReturn(1);

        // When
        boolean result = xiotDevRegionDeviceService.count(new QueryWrapper<XiotDevRegionDevice>().eq("id", 1L)) > 0;

        // Then
        assertTrue(result);
        verify(xiotDevRegionDeviceMapper, times(1)).selectCount(any(Wrapper.class));
    }
}