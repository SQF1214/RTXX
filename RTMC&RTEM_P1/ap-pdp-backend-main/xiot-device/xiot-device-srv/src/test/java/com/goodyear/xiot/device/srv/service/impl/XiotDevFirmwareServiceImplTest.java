package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.XiotDevFirmware;
import com.goodyear.xiot.device.srv.mapper.XiotDevFirmwareMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class XiotDevFirmwareServiceImplTest {

    @InjectMocks
    private XiotDevFirmwareServiceImpl firmwareService;

    @Mock
    private XiotDevFirmwareMapper firmwareMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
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
}