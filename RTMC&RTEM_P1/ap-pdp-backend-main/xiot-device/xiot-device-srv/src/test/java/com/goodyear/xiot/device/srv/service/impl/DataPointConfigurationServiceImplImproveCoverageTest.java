package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import com.goodyear.xiot.device.srv.mapper.DataPointConfigurationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DataPointConfigurationServiceImplImproveCoverageTest {

    @InjectMocks
    private DataPointConfigurationServiceImpl dataPointConfigurationService;

    @Mock
    private DataPointConfigurationMapper dataPointConfigurationMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(dataPointConfigurationService, dataPointConfigurationMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testSaveDataPointConfiguration() {
        // Given
        DataPointConfiguration configuration = new DataPointConfiguration();
        configuration.setId(1);
        configuration.setDataPointId("P-E-3-PH-1");
        configuration.setDataPointType("PH");
        configuration.setSensorId("P-E-3-PH-1");
        configuration.setDataType("float");
        configuration.setUnit("PH");
        configuration.setCreateTime(LocalDateTime.now());
        configuration.setUpdateTime(LocalDateTime.now());

        when(dataPointConfigurationMapper.insert(configuration)).thenReturn(1);

        // When
        boolean result = dataPointConfigurationService.save(configuration);

        // Then
        assertTrue(result);
        verify(dataPointConfigurationMapper, times(1)).insert(configuration);
    }

    @Test
    void testUpdateDataPointConfiguration() {
        // Given
        DataPointConfiguration configuration = new DataPointConfiguration();
        configuration.setId(1);
        configuration.setDataPointId("P-E-3-PH-1");
        configuration.setDataPointType("PH");
        configuration.setSensorId("P-E-3-PH-1");
        configuration.setDataType("float");
        configuration.setUnit("PH");
        configuration.setUpdateTime(LocalDateTime.now());

        when(dataPointConfigurationMapper.updateById(configuration)).thenReturn(1);

        // When
        boolean result = dataPointConfigurationService.updateById(configuration);

        // Then
        assertTrue(result);
        verify(dataPointConfigurationMapper, times(1)).updateById(configuration);
    }

    @Test
    void testGetDataPointConfigurationById() {
        // Given
        Integer id = 1;
        DataPointConfiguration configuration = new DataPointConfiguration();
        configuration.setId(id);
        configuration.setDataPointId("P-E-3-PH-1");
        configuration.setDataPointType("PH");
        configuration.setSensorId("P-E-3-PH-1");
        configuration.setDataType("float");
        configuration.setUnit("PH");

        when(dataPointConfigurationMapper.selectById(id)).thenReturn(configuration);

        // When
        DataPointConfiguration result = dataPointConfigurationService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("P-E-3-PH-1", result.getDataPointId());
        verify(dataPointConfigurationMapper, times(1)).selectById(id);
    }

    @Test
    void testRemoveDataPointConfigurationById() {
        // Given
        Integer id = 1;
        when(dataPointConfigurationMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = dataPointConfigurationService.removeById(id);

        // Then
        assertTrue(result);
        verify(dataPointConfigurationMapper, times(1)).deleteById(id);
    }
}