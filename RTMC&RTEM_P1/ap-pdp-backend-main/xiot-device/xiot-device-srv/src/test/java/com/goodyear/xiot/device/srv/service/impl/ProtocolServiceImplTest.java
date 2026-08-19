package com.goodyear.xiot.device.srv.service.impl;

import com.goodyear.xiot.device.srv.entity.XiotDevProtocol;
import com.goodyear.xiot.device.srv.mapper.ProtocolMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProtocolServiceImplTest {

    @InjectMocks
    private ProtocolServiceImpl protocolService;

    @Mock
    private ProtocolMapper protocolMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testSaveProtocol() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("Test Protocol");

        when(protocolMapper.insert(any(XiotDevProtocol.class))).thenReturn(1);

        // When
        boolean result = protocolService.save(protocol);

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).insert(any(XiotDevProtocol.class));
    }

    @Test
    void testUpdateProtocol() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("Updated Protocol");

        when(protocolMapper.updateById(any(XiotDevProtocol.class))).thenReturn(1);

        // When
        boolean result = protocolService.updateById(protocol);

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).updateById(any(XiotDevProtocol.class));
    }

    @Test
    void testRemoveProtocol() {
        // Given
        Long protocolId = 1L;

        when(protocolMapper.deleteById(protocolId)).thenReturn(1);

        // When
        boolean result = protocolService.removeById(protocolId);

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).deleteById(protocolId);
    }

    @Test
    void testGetProtocolById() {
        // Given
        Long protocolId = 1L;
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(protocolId);
        protocol.setName("Test Protocol");

        when(protocolMapper.selectById(protocolId)).thenReturn(protocol);

        // When
        XiotDevProtocol result = protocolService.getById(protocolId);

        // Then
        assertNotNull(result);
        assertEquals(protocolId, result.getId());
        assertEquals("Test Protocol", result.getName());
        verify(protocolMapper, times(1)).selectById(protocolId);
    }
}