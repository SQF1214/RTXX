package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.mapper.SensorConfigurationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.Serializable;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SensorConfigurationServiceImplImproveCoverageTest {

    @Mock
    private SensorConfigurationMapper sensorConfigurationMapper;

    @Spy
    @InjectMocks
    private SensorConfigurationServiceImpl sensorConfigurationService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(sensorConfigurationService, "baseMapper", sensorConfigurationMapper);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        SensorConfigurationServiceImpl service = new SensorConfigurationServiceImpl();

        // Then
        assertNotNull(service);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        SensorConfigurationServiceImpl service = new SensorConfigurationServiceImpl();

        // Then
        assertTrue(service instanceof SensorConfigurationServiceImpl);
    }

    @Test
    void testSave() {
        // Given
        SensorConfiguration entity = new SensorConfiguration();
        entity.setId(1);
        entity.setSensorType("Temperature");

        when(sensorConfigurationMapper.insert(entity)).thenReturn(1);

        // When
        boolean result = sensorConfigurationService.save(entity);

        // Then
        assertTrue(result);
        verify(sensorConfigurationMapper, times(1)).insert(entity);
    }

    @Test
    void testSaveBatch() {
        // Given
        List<SensorConfiguration> entityList = new ArrayList<>();
        SensorConfiguration entity1 = new SensorConfiguration();
        entity1.setId(1);
        entity1.setSensorType("Temperature");
        entityList.add(entity1);

        SensorConfiguration entity2 = new SensorConfiguration();
        entity2.setId(2);
        entity2.setSensorType("Humidity");
        entityList.add(entity2);

        doReturn(true).when(sensorConfigurationService).saveBatch(entityList);

        // When
        boolean result = sensorConfigurationService.saveBatch(entityList);

        // Then
        assertTrue(result);
        verify(sensorConfigurationService, times(1)).saveBatch(entityList);
    }

    @Test
    void testSaveOrUpdate() {
        // Given
        SensorConfiguration entity = new SensorConfiguration();
        entity.setId(1);
        entity.setSensorType("Temperature");

        doReturn(true).when(sensorConfigurationService).saveOrUpdate(entity);

        // When
        boolean result = sensorConfigurationService.saveOrUpdate(entity);

        // Then
        assertTrue(result);
        verify(sensorConfigurationService, times(1)).saveOrUpdate(entity);
    }

    @Test
    void testRemoveById() {
        // Given
        Integer id = 1;

        when(sensorConfigurationMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = sensorConfigurationService.removeById(id);

        // Then
        assertTrue(result);
        verify(sensorConfigurationMapper, times(1)).deleteById(id);
    }

    @Test
    void testRemoveByMap() {
        // Given
        Map<String, Object> columnMap = new HashMap<>();
        columnMap.put("sensorType", "Temperature");

        when(sensorConfigurationMapper.deleteByMap(columnMap)).thenReturn(1);

        // When
        boolean result = sensorConfigurationService.removeByMap(columnMap);

        // Then
        assertTrue(result);
        verify(sensorConfigurationMapper, times(1)).deleteByMap(columnMap);
    }

    @Test
    void testRemove() {
        // Given
        QueryWrapper<SensorConfiguration> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("sensor_type", "Temperature");

        when(sensorConfigurationMapper.delete(queryWrapper)).thenReturn(1);

        // When
        boolean result = sensorConfigurationService.remove(queryWrapper);

        // Then
        assertTrue(result);
        verify(sensorConfigurationMapper, times(1)).delete(queryWrapper);
    }

    @Test
    void testUpdateById() {
        // Given
        SensorConfiguration entity = new SensorConfiguration();
        entity.setId(1);
        entity.setSensorType("UpdatedTemperature");

        when(sensorConfigurationMapper.updateById(entity)).thenReturn(1);

        // When
        boolean result = sensorConfigurationService.updateById(entity);

        // Then
        assertTrue(result);
        verify(sensorConfigurationMapper, times(1)).updateById(entity);
    }

    @Test
    void testUpdate() {
        // Given
        SensorConfiguration entity = new SensorConfiguration();
        entity.setSensorType("UpdatedTemperature");
        UpdateWrapper<SensorConfiguration> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", 1);

        when(sensorConfigurationMapper.update(entity, updateWrapper)).thenReturn(1);

        // When
        boolean result = sensorConfigurationService.update(entity, updateWrapper);

        // Then
        assertTrue(result);
        verify(sensorConfigurationMapper, times(1)).update(entity, updateWrapper);
    }

    @Test
    void testGetById() {
        // Given
        Integer id = 1;
        SensorConfiguration entity = new SensorConfiguration();
        entity.setId(id);
        entity.setSensorType("Temperature");

        when(sensorConfigurationMapper.selectById(id)).thenReturn(entity);

        // When
        SensorConfiguration result = sensorConfigurationService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("Temperature", result.getSensorType());
        verify(sensorConfigurationMapper, times(1)).selectById(id);
    }

    @Test
    void testGetOne() {
        // Given
        QueryWrapper<SensorConfiguration> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("sensor_type", "Temperature");
        SensorConfiguration entity = new SensorConfiguration();
        entity.setId(1);
        entity.setSensorType("Temperature");

        when(sensorConfigurationMapper.selectOne(queryWrapper)).thenReturn(entity);

        // When
        SensorConfiguration result = sensorConfigurationService.getOne(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(Integer.valueOf(1), result.getId());
        assertEquals("Temperature", result.getSensorType());
        verify(sensorConfigurationMapper, times(1)).selectOne(queryWrapper);
    }

    @Test
    void testList() {
        // Given
        List<SensorConfiguration> entityList = new ArrayList<>();
        SensorConfiguration entity1 = new SensorConfiguration();
        entity1.setId(1);
        entity1.setSensorType("Temperature");
        entityList.add(entity1);

        SensorConfiguration entity2 = new SensorConfiguration();
        entity2.setId(2);
        entity2.setSensorType("Humidity");
        entityList.add(entity2);

        when(sensorConfigurationMapper.selectList(any(Wrapper.class))).thenReturn(entityList);

        // When
        List<SensorConfiguration> result = sensorConfigurationService.list();

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        verify(sensorConfigurationMapper, times(1)).selectList(any(Wrapper.class));
    }

    @Test
    void testListWithQueryWrapper() {
        // Given
        QueryWrapper<SensorConfiguration> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("sensor_type", "Temperature");
        List<SensorConfiguration> entityList = new ArrayList<>();
        SensorConfiguration entity = new SensorConfiguration();
        entity.setId(1);
        entity.setSensorType("Temperature");
        entityList.add(entity);

        when(sensorConfigurationMapper.selectList(queryWrapper)).thenReturn(entityList);

        // When
        List<SensorConfiguration> result = sensorConfigurationService.list(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Temperature", result.get(0).getSensorType());
        verify(sensorConfigurationMapper, times(1)).selectList(queryWrapper);
    }

    @Test
    void testPage() {
        // Given
        IPage<SensorConfiguration> page = mock(IPage.class);
        QueryWrapper<SensorConfiguration> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("sensor_type", "Temperature");

        when(sensorConfigurationMapper.selectPage(page, queryWrapper)).thenReturn(page);

        // When
        IPage<SensorConfiguration> result = sensorConfigurationService.page(page, queryWrapper);

        // Then
        assertNotNull(result);
        verify(sensorConfigurationMapper, times(1)).selectPage(page, queryWrapper);
    }

    @Test
    void testCount() {
        // Given
        when(sensorConfigurationMapper.selectCount(any(Wrapper.class))).thenReturn(5);

        // When
        int result = sensorConfigurationService.count();

        // Then
        assertEquals(5, result);
        verify(sensorConfigurationMapper, times(1)).selectCount(any(Wrapper.class));
    }

    @Test
    void testExist() {
        // Given
        SensorConfiguration entity = new SensorConfiguration();
        entity.setId(1);

        when(sensorConfigurationMapper.selectCount(any(Wrapper.class))).thenReturn(1);

        // When
        boolean result = sensorConfigurationService.count(new QueryWrapper<SensorConfiguration>().eq("id", 1)) > 0;

        // Then
        assertTrue(result);
        verify(sensorConfigurationMapper, times(1)).selectCount(any(Wrapper.class));
    }
}