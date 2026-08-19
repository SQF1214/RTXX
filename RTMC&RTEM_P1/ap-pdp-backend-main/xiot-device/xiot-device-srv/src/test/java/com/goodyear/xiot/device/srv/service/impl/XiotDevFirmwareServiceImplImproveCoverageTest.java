package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.entity.XiotDevFirmware;
import com.goodyear.xiot.device.srv.mapper.XiotDevFirmwareMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class XiotDevFirmwareServiceImplImproveCoverageTest {

    @Spy
    @InjectMocks
    private XiotDevFirmwareServiceImpl firmwareService;

    @Mock
    private XiotDevFirmwareMapper firmwareMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(firmwareService, firmwareMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testSaveFirmware() {
        // Given
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(1L);
        firmware.setVersion("1.0.0");

        when(firmwareMapper.insert(any(XiotDevFirmware.class))).thenReturn(1);

        // When
        boolean result = firmwareService.save(firmware);

        // Then
        assertTrue(result);
        verify(firmwareMapper, times(1)).insert(any(XiotDevFirmware.class));
    }

    @Test
    void testSaveFirmwareWithFalseResult() {
        // Given
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(1L);
        firmware.setVersion("1.0.0");

        when(firmwareMapper.insert(any(XiotDevFirmware.class))).thenReturn(0);

        // When
        boolean result = firmwareService.save(firmware);

        // Then
        assertFalse(result);
        verify(firmwareMapper, times(1)).insert(any(XiotDevFirmware.class));
    }

    @Test
    void testUpdateFirmware() {
        // Given
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(1L);
        firmware.setVersion("2.0.0");

        when(firmwareMapper.updateById(any(XiotDevFirmware.class))).thenReturn(1);

        // When
        boolean result = firmwareService.updateById(firmware);

        // Then
        assertTrue(result);
        verify(firmwareMapper, times(1)).updateById(any(XiotDevFirmware.class));
    }

    @Test
    void testUpdateFirmwareWithFalseResult() {
        // Given
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(1L);
        firmware.setVersion("2.0.0");

        when(firmwareMapper.updateById(any(XiotDevFirmware.class))).thenReturn(0);

        // When
        boolean result = firmwareService.updateById(firmware);

        // Then
        assertFalse(result);
        verify(firmwareMapper, times(1)).updateById(any(XiotDevFirmware.class));
    }

    @Test
    void testRemoveFirmware() {
        // Given
        Long firmwareId = 1L;

        when(firmwareMapper.deleteById(firmwareId)).thenReturn(1);

        // When
        boolean result = firmwareService.removeById(firmwareId);

        // Then
        assertTrue(result);
        verify(firmwareMapper, times(1)).deleteById(firmwareId);
    }

    @Test
    void testRemoveFirmwareWithFalseResult() {
        // Given
        Long firmwareId = 1L;

        when(firmwareMapper.deleteById(firmwareId)).thenReturn(0);

        // When
        boolean result = firmwareService.removeById(firmwareId);

        // Then
        assertFalse(result);
        verify(firmwareMapper, times(1)).deleteById(firmwareId);
    }

    @Test
    void testGetFirmwareById() {
        // Given
        Long firmwareId = 1L;
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(firmwareId);
        firmware.setVersion("1.0.0");

        when(firmwareMapper.selectById(firmwareId)).thenReturn(firmware);

        // When
        XiotDevFirmware result = firmwareService.getById(firmwareId);

        // Then
        assertNotNull(result);
        assertEquals(firmwareId, result.getId());
        assertEquals("1.0.0", result.getVersion());
        verify(firmwareMapper, times(1)).selectById(firmwareId);
    }

    @Test
    void testGetFirmwareByIdWithNullResult() {
        // Given
        Long firmwareId = 1L;

        when(firmwareMapper.selectById(firmwareId)).thenReturn(null);

        // When
        XiotDevFirmware result = firmwareService.getById(firmwareId);

        // Then
        assertNull(result);
        verify(firmwareMapper, times(1)).selectById(firmwareId);
    }

    @Test
    void testListAllFirmwares() {
        // Given
        List<XiotDevFirmware> firmwareList = new ArrayList<>();
        XiotDevFirmware firmware1 = new XiotDevFirmware();
        firmware1.setId(1L);
        firmware1.setVersion("1.0.0");
        firmwareList.add(firmware1);

        XiotDevFirmware firmware2 = new XiotDevFirmware();
        firmware2.setId(2L);
        firmware2.setVersion("2.0.0");
        firmwareList.add(firmware2);

        when(firmwareMapper.selectList(any())).thenReturn(firmwareList);

        // When
        List<XiotDevFirmware> result = firmwareService.list();

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        verify(firmwareMapper, times(1)).selectList(any());
    }

    @Test
    void testListAllFirmwaresEmptyResult() {
        // Given
        when(firmwareMapper.selectList(any())).thenReturn(new ArrayList<>());

        // When
        List<XiotDevFirmware> result = firmwareService.list();

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(firmwareMapper, times(1)).selectList(any());
    }

    @Test
    void testGetFirmwareByVersion() {
        // Given
        String version = "1.0.0";
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(1L);
        firmware.setVersion(version);

        QueryWrapper<XiotDevFirmware> queryWrapper = Wrappers.<XiotDevFirmware>query().eq("version", version);
        when(firmwareMapper.selectOne(any(QueryWrapper.class))).thenReturn(firmware);

        // When
        XiotDevFirmware result = firmwareService.getOne(queryWrapper);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(version, result.getVersion());
        verify(firmwareMapper, times(1)).selectOne(any(QueryWrapper.class));
    }

    @Test
    void testGetFirmwareByVersionWithNullResult() {
        // Given
        String version = "1.0.0";
        QueryWrapper<XiotDevFirmware> queryWrapper = Wrappers.<XiotDevFirmware>query().eq("version", version);
        when(firmwareMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

        // When
        XiotDevFirmware result = firmwareService.getOne(queryWrapper);

        // Then
        assertNull(result);
        verify(firmwareMapper, times(1)).selectOne(any(QueryWrapper.class));
    }
}