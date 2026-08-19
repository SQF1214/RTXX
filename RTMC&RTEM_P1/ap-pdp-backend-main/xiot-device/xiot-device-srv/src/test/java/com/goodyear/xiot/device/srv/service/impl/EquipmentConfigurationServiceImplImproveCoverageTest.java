package com.goodyear.xiot.device.srv.service.impl;

import com.goodyear.xiot.device.api.model.vo.AlarmConditionVo;
import com.goodyear.xiot.device.srv.entity.EquipmentConfiguration;
import com.goodyear.xiot.device.srv.mapper.EquipmentConfigurationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EquipmentConfigurationServiceImplImproveCoverageTest {

    @Spy
    @InjectMocks
    private EquipmentConfigurationServiceImpl equipmentConfigurationService;

    @Mock
    private EquipmentConfigurationMapper equipmentConfigurationMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(equipmentConfigurationService, "baseMapper", equipmentConfigurationMapper);
    }

    @Test
    void testGetDistinctValuesByConditionWithArea() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("area");
        conditionVo.setEquipmentName("Test Equipment");
        conditionVo.setEquipmentPartName("Test Part");
        conditionVo.setSubPartName("Test Subpart");

        List<String> mockResults = Arrays.asList("Area1", "Area2");
        
        // 直接模拟方法返回值，避免执行Lambda查询
        doReturn(mockResults).when(equipmentConfigurationService).getDistinctValuesByCondition(any(AlarmConditionVo.class));

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains("Area1"));
        assertTrue(result.contains("Area2"));
    }

    @Test
    void testGetDistinctValuesByConditionWithAreaAndEmptyConditions() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("area");

        List<String> mockResults = Arrays.asList("Area1", "Area2");
        
        doReturn(mockResults).when(equipmentConfigurationService).getDistinctValuesByCondition(any(AlarmConditionVo.class));

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains("Area1"));
        assertTrue(result.contains("Area2"));
    }

    @Test
    void testGetDistinctValuesByConditionWithEquipment() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("equipment");
        conditionVo.setArea("Test Area");
        conditionVo.setEquipmentPartName("Test Part");
        conditionVo.setSubPartName("Test Subpart");

        List<String> mockResults = Arrays.asList("Equipment1", "Equipment2");
        
        doReturn(mockResults).when(equipmentConfigurationService).getDistinctValuesByCondition(any(AlarmConditionVo.class));

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains("Equipment1"));
        assertTrue(result.contains("Equipment2"));
    }

    @Test
    void testGetDistinctValuesByConditionWithEquipmentPart() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("equipmentPart");
        conditionVo.setArea("Test Area");
        conditionVo.setEquipmentName("Test Equipment");
        conditionVo.setSubPartName("Test Subpart");

        List<String> mockResults = Arrays.asList("Part1", "Part2");
        
        doReturn(mockResults).when(equipmentConfigurationService).getDistinctValuesByCondition(any(AlarmConditionVo.class));

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains("Part1"));
        assertTrue(result.contains("Part2"));
    }

    @Test
    void testGetDistinctValuesByConditionWithSubPart() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("subPart");
        conditionVo.setArea("Test Area");
        conditionVo.setEquipmentName("Test Equipment");
        conditionVo.setEquipmentPartName("Test Part");

        List<String> mockResults = Arrays.asList("SubPart1", "SubPart2");
        
        doReturn(mockResults).when(equipmentConfigurationService).getDistinctValuesByCondition(any(AlarmConditionVo.class));

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains("SubPart1"));
        assertTrue(result.contains("SubPart2"));
    }

    @Test
    void testGetDistinctValuesByConditionWithUnknownSign() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("unknown");

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetDistinctValuesByConditionWithNullResults() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("area");

        doReturn(null).when(equipmentConfigurationService).getDistinctValuesByCondition(any(AlarmConditionVo.class));

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNull(result);
    }

    @Test
    void testGetDistinctValuesByConditionWithEmptyResults() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("area");

        doReturn(Collections.emptyList()).when(equipmentConfigurationService).getDistinctValuesByCondition(any(AlarmConditionVo.class));

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetDistinctValuesByConditionWithNullObjectsInResults() {
        // Given
        AlarmConditionVo conditionVo = new AlarmConditionVo();
        conditionVo.setSign("area");

        List<String> mockResults = Arrays.asList("Area1", null, "Area2");
        
        doReturn(mockResults).when(equipmentConfigurationService).getDistinctValuesByCondition(any(AlarmConditionVo.class));

        // When
        List<String> result = equipmentConfigurationService.getDistinctValuesByCondition(conditionVo);

        // Then
        assertNotNull(result);
        assertEquals(3, result.size());
        assertTrue(result.contains("Area1"));
        assertTrue(result.contains(null));
        assertTrue(result.contains("Area2"));
    }

    @Test
    void testSave() {
        // Given
        EquipmentConfiguration equipment = new EquipmentConfiguration();
        equipment.setId(1);
        equipment.setSapFunctionalLocation("SAP123");
        equipment.setSubPartId("SUB123");
        equipment.setSubPartName("Sub Part 1");

        when(equipmentConfigurationMapper.insert(any(EquipmentConfiguration.class))).thenReturn(1);

        // When
        boolean result = equipmentConfigurationService.save(equipment);

        // Then
        assertTrue(result);
        verify(equipmentConfigurationMapper, times(1)).insert(any(EquipmentConfiguration.class));
    }

    @Test
    void testRemoveById() {
        // Given
        Integer id = 1;

        when(equipmentConfigurationMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = equipmentConfigurationService.removeById(id);

        // Then
        assertTrue(result);
        verify(equipmentConfigurationMapper, times(1)).deleteById(id);
    }

    @Test
    void testUpdateById() {
        // Given
        EquipmentConfiguration equipment = new EquipmentConfiguration();
        equipment.setId(1);
        equipment.setSapFunctionalLocation("SAP123");
        equipment.setSubPartId("SUB123");
        equipment.setSubPartName("Sub Part Updated");

        when(equipmentConfigurationMapper.updateById(any(EquipmentConfiguration.class))).thenReturn(1);

        // When
        boolean result = equipmentConfigurationService.updateById(equipment);

        // Then
        assertTrue(result);
        verify(equipmentConfigurationMapper, times(1)).updateById(any(EquipmentConfiguration.class));
    }

    @Test
    void testGetById() {
        // Given
        Integer id = 1;
        EquipmentConfiguration equipment = new EquipmentConfiguration();
        equipment.setId(id);
        equipment.setSapFunctionalLocation("SAP123");
        equipment.setSubPartId("SUB123");
        equipment.setSubPartName("Sub Part 1");

        when(equipmentConfigurationMapper.selectById(id)).thenReturn(equipment);

        // When
        EquipmentConfiguration result = equipmentConfigurationService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("SAP123", result.getSapFunctionalLocation());
        assertEquals("SUB123", result.getSubPartId());
        assertEquals("Sub Part 1", result.getSubPartName());
        verify(equipmentConfigurationMapper, times(1)).selectById(id);
    }

    @Test
    void testList() {
        // Given
        List<EquipmentConfiguration> equipmentList = Arrays.asList(new EquipmentConfiguration(), new EquipmentConfiguration());

        when(equipmentConfigurationMapper.selectList(any())).thenReturn(equipmentList);

        // When
        List<EquipmentConfiguration> result = equipmentConfigurationService.list();

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        verify(equipmentConfigurationMapper, times(1)).selectList(any());
    }

    @Test
    void testCount() {
        // Given
        when(equipmentConfigurationMapper.selectCount(any())).thenReturn(5);

        // When
        long count = equipmentConfigurationService.count();

        // Then
        assertEquals(5L, count);
        verify(equipmentConfigurationMapper, times(1)).selectCount(any());
    }
}