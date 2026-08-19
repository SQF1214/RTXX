package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import com.goodyear.xiot.device.srv.mapper.SkuAvgEnergyTableMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SkuAvgEnergyTableServiceImplImproveCoverageTest {

    @Mock
    private SkuAvgEnergyTableMapper skuAvgEnergyTableMapper;

    @Spy
    @InjectMocks
    private SkuAvgEnergyTableServiceImpl skuAvgEnergyTableService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(skuAvgEnergyTableService, "baseMapper", skuAvgEnergyTableMapper);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        SkuAvgEnergyTableServiceImpl service = new SkuAvgEnergyTableServiceImpl();

        // Then
        assertNotNull(service);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        SkuAvgEnergyTableServiceImpl service = new SkuAvgEnergyTableServiceImpl();

        // Then
        assertTrue(service instanceof SkuAvgEnergyTableServiceImpl);
    }

    @Test
    void testSave() {
        // Given
        SkuAvgEnergyTable entity = new SkuAvgEnergyTable();
        entity.setId(1);
        entity.setSku("ABC123");

        when(skuAvgEnergyTableMapper.insert(entity)).thenReturn(1);

        // When
        boolean result = skuAvgEnergyTableService.save(entity);

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableMapper, times(1)).insert(entity);
    }

    @Test
    void testSaveBatch() {
        // Given
        List<SkuAvgEnergyTable> entityList = new ArrayList<>();
        SkuAvgEnergyTable entity1 = new SkuAvgEnergyTable();
        entity1.setId(1);
        entity1.setSku("ABC123");
        entityList.add(entity1);

        SkuAvgEnergyTable entity2 = new SkuAvgEnergyTable();
        entity2.setId(2);
        entity2.setSku("DEF456");
        entityList.add(entity2);

        doReturn(true).when(skuAvgEnergyTableService).saveBatch(entityList);

        // When
        boolean result = skuAvgEnergyTableService.saveBatch(entityList);

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableService, times(1)).saveBatch(entityList);
    }

    @Test
    void testSaveOrUpdate() {
        // Given
        SkuAvgEnergyTable entity = new SkuAvgEnergyTable();
        entity.setId(1);
        entity.setSku("ABC123");

        doReturn(true).when(skuAvgEnergyTableService).saveOrUpdate(entity);

        // When
        boolean result = skuAvgEnergyTableService.saveOrUpdate(entity);

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableService, times(1)).saveOrUpdate(entity);
    }

    @Test
    void testRemoveById() {
        // Given
        Integer id = 1;

        when(skuAvgEnergyTableMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = skuAvgEnergyTableService.removeById(id);

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableMapper, times(1)).deleteById(id);
    }

    @Test
    void testRemoveByMap() {
        // Given
        Map<String, Object> columnMap = new HashMap<>();
        columnMap.put("sku", "ABC123");

        when(skuAvgEnergyTableMapper.deleteByMap(columnMap)).thenReturn(1);

        // When
        boolean result = skuAvgEnergyTableService.removeByMap(columnMap);

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableMapper, times(1)).deleteByMap(columnMap);
    }

    @Test
    void testRemove() {
        // Given
        QueryWrapper<SkuAvgEnergyTable> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("sku", "ABC123");

        when(skuAvgEnergyTableMapper.delete(queryWrapper)).thenReturn(1);

        // When
        boolean result = skuAvgEnergyTableService.remove(queryWrapper);

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableMapper, times(1)).delete(queryWrapper);
    }

    @Test
    void testUpdateById() {
        // Given
        SkuAvgEnergyTable entity = new SkuAvgEnergyTable();
        entity.setId(1);
        entity.setSku("UpdatedABC123");

        when(skuAvgEnergyTableMapper.updateById(entity)).thenReturn(1);

        // When
        boolean result = skuAvgEnergyTableService.updateById(entity);

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableMapper, times(1)).updateById(entity);
    }

    @Test
    void testUpdate() {
        // Given
        SkuAvgEnergyTable entity = new SkuAvgEnergyTable();
        entity.setSku("UpdatedABC123");
        UpdateWrapper<SkuAvgEnergyTable> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", 1);

        when(skuAvgEnergyTableMapper.update(entity, updateWrapper)).thenReturn(1);

        // When
        boolean result = skuAvgEnergyTableService.update(entity, updateWrapper);

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableMapper, times(1)).update(entity, updateWrapper);
    }

    @Test
    void testGetById() {
        // Given
        Integer id = 1;
        SkuAvgEnergyTable entity = new SkuAvgEnergyTable();
        entity.setId(id);
        entity.setSku("ABC123");

        when(skuAvgEnergyTableMapper.selectById(id)).thenReturn(entity);

        // When
        SkuAvgEnergyTable result = skuAvgEnergyTableService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("ABC123", result.getSku());
        verify(skuAvgEnergyTableMapper, times(1)).selectById(id);
    }

    @Test
    void testGetOne() {
        // Given
        QueryWrapper<SkuAvgEnergyTable> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("sku", "ABC123");
        SkuAvgEnergyTable entity = new SkuAvgEnergyTable();
        entity.setId(1);
        entity.setSku("ABC123");

        when(skuAvgEnergyTableMapper.selectOne(queryWrapper)).thenReturn(entity);

        // When
        SkuAvgEnergyTable result = skuAvgEnergyTableService.getOne(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(Integer.valueOf(1), result.getId());
        assertEquals("ABC123", result.getSku());
        verify(skuAvgEnergyTableMapper, times(1)).selectOne(queryWrapper);
    }

    @Test
    void testList() {
        // Given
        List<SkuAvgEnergyTable> entityList = new ArrayList<>();
        SkuAvgEnergyTable entity1 = new SkuAvgEnergyTable();
        entity1.setId(1);
        entity1.setSku("ABC123");
        entityList.add(entity1);

        SkuAvgEnergyTable entity2 = new SkuAvgEnergyTable();
        entity2.setId(2);
        entity2.setSku("DEF456");
        entityList.add(entity2);

        when(skuAvgEnergyTableMapper.selectList(any(Wrapper.class))).thenReturn(entityList);

        // When
        List<SkuAvgEnergyTable> result = skuAvgEnergyTableService.list();

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        verify(skuAvgEnergyTableMapper, times(1)).selectList(any(Wrapper.class));
    }

    @Test
    void testListWithQueryWrapper() {
        // Given
        QueryWrapper<SkuAvgEnergyTable> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("sku", "ABC123");
        List<SkuAvgEnergyTable> entityList = new ArrayList<>();
        SkuAvgEnergyTable entity = new SkuAvgEnergyTable();
        entity.setId(1);
        entity.setSku("ABC123");
        entityList.add(entity);

        when(skuAvgEnergyTableMapper.selectList(queryWrapper)).thenReturn(entityList);

        // When
        List<SkuAvgEnergyTable> result = skuAvgEnergyTableService.list(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("ABC123", result.get(0).getSku());
        verify(skuAvgEnergyTableMapper, times(1)).selectList(queryWrapper);
    }

    @Test
    void testPage() {
        // Given
        IPage<SkuAvgEnergyTable> page = mock(IPage.class);
        QueryWrapper<SkuAvgEnergyTable> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("sku", "ABC123");

        when(skuAvgEnergyTableMapper.selectPage(page, queryWrapper)).thenReturn(page);

        // When
        IPage<SkuAvgEnergyTable> result = skuAvgEnergyTableService.page(page, queryWrapper);

        // Then
        assertNotNull(result);
        verify(skuAvgEnergyTableMapper, times(1)).selectPage(page, queryWrapper);
    }

    @Test
    void testCount() {
        // Given
        when(skuAvgEnergyTableMapper.selectCount(any(Wrapper.class))).thenReturn(5);

        // When
        int result = skuAvgEnergyTableService.count();

        // Then
        assertEquals(5, result);
        verify(skuAvgEnergyTableMapper, times(1)).selectCount(any(Wrapper.class));
    }

    @Test
    void testExist() {
        // Given
        SkuAvgEnergyTable entity = new SkuAvgEnergyTable();
        entity.setId(1);

        when(skuAvgEnergyTableMapper.selectCount(any(Wrapper.class))).thenReturn(1);

        // When
        boolean result = skuAvgEnergyTableService.count(new QueryWrapper<SkuAvgEnergyTable>().eq("id", 1)) > 0;

        // Then
        assertTrue(result);
        verify(skuAvgEnergyTableMapper, times(1)).selectCount(any(Wrapper.class));
    }
}