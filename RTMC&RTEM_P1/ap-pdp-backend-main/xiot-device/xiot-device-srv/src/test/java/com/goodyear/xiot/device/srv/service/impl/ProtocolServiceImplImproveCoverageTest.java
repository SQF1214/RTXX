package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.entity.XiotDevProtocol;
import com.goodyear.xiot.device.srv.mapper.ProtocolMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProtocolServiceImplImproveCoverageTest {

    @InjectMocks
    private ProtocolServiceImpl protocolService;

    @Mock
    private ProtocolMapper protocolMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 使用反射设置mapper字段
        try {
            ReflectionTestUtils.setField(protocolService, "baseMapper", protocolMapper);
        } catch (Exception e) {
            // 忽略异常，某些方法可能不需要mapper
        }
    }

    @Test
    void testSave() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("MQTT");
        protocol.setUrl("tcp://localhost:1883");
        protocol.setCreateDate(LocalDate.now());
        protocol.setCreateBy(1L);
        protocol.setMode("TCP");

        when(protocolMapper.insert(any(XiotDevProtocol.class))).thenReturn(1);

        // When
        boolean result = protocolService.save(protocol);

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).insert(any(XiotDevProtocol.class));
    }

    @Test
    void testRemoveById() {
        // Given
        Long id = 1L;

        when(protocolMapper.deleteById(id)).thenReturn(1);

        // When
        boolean result = protocolService.removeById(id);

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).deleteById(id);
    }

    @Test
    void testRemoveByMap() {
        // Given
        when(protocolMapper.delete(any(QueryWrapper.class))).thenReturn(1);

        // When
        boolean result = protocolService.remove(new QueryWrapper<XiotDevProtocol>().eq("name", "MQTT"));

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).delete(any(QueryWrapper.class));
    }

    @Test
    void testRemoveByIds() {
        // Given
        List<Long> ids = Arrays.asList(1L, 2L, 3L);

        when(protocolMapper.deleteBatchIds(ids)).thenReturn(3);

        // When
        boolean result = protocolService.removeByIds(ids);

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).deleteBatchIds(ids);
    }

    @Test
    void testUpdateById() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("Updated MQTT");

        when(protocolMapper.updateById(any(XiotDevProtocol.class))).thenReturn(1);

        // When
        boolean result = protocolService.updateById(protocol);

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).updateById(any(XiotDevProtocol.class));
    }

    @Test
    void testUpdate() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setName("Updated MQTT");
        
        when(protocolMapper.update(any(XiotDevProtocol.class), any(QueryWrapper.class))).thenReturn(1);

        // When
        boolean result = protocolService.update(protocol, new QueryWrapper<XiotDevProtocol>().eq("id", 1L));

        // Then
        assertTrue(result);
        verify(protocolMapper, times(1)).update(any(XiotDevProtocol.class), any(QueryWrapper.class));
    }

    @Test
    void testGetById() {
        // Given
        Long id = 1L;
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(id);
        protocol.setName("MQTT");

        when(protocolMapper.selectById(id)).thenReturn(protocol);

        // When
        XiotDevProtocol result = protocolService.getById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("MQTT", result.getName());
        verify(protocolMapper, times(1)).selectById(id);
    }

    @Test
    void testGetByIdWithEntity() {
        // Given
        XiotDevProtocol dbProtocol = new XiotDevProtocol();
        dbProtocol.setId(1L);
        dbProtocol.setName("MQTT");

        when(protocolMapper.selectOne(any(QueryWrapper.class))).thenReturn(dbProtocol);

        // When
        XiotDevProtocol result = protocolService.getOne(new QueryWrapper<XiotDevProtocol>().eq("id", 1L));

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("MQTT", result.getName());
        verify(protocolMapper, times(1)).selectOne(any(QueryWrapper.class));
    }

    @Test
    void testGetByIds() {
        // Given
        List<Long> ids = Arrays.asList(1L, 2L);
        List<XiotDevProtocol> protocols = new ArrayList<>();
        
        XiotDevProtocol protocol1 = new XiotDevProtocol();
        protocol1.setId(1L);
        protocol1.setName("MQTT");
        
        XiotDevProtocol protocol2 = new XiotDevProtocol();
        protocol2.setId(2L);
        protocol2.setName("HTTP");
        
        protocols.add(protocol1);
        protocols.add(protocol2);

        when(protocolMapper.selectBatchIds(ids)).thenReturn(protocols);

        // When
        List<XiotDevProtocol> result = protocolService.listByIds(ids);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("MQTT", result.get(0).getName());
        assertEquals("HTTP", result.get(1).getName());
        verify(protocolMapper, times(1)).selectBatchIds(ids);
    }

    @Test
    void testGetByMap() {
        // Given
        List<XiotDevProtocol> protocols = new ArrayList<>();
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("MQTT");
        protocols.add(protocol);

        when(protocolMapper.selectByMap(anyMap())).thenReturn(protocols);

        // When
        List<XiotDevProtocol> result = protocolService.listByMap(java.util.Collections.singletonMap("name", "MQTT"));

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("MQTT", result.get(0).getName());
        verify(protocolMapper, times(1)).selectByMap(anyMap());
    }

    @Test
    void testGetOne() {
        // Given
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("MQTT");

        when(protocolMapper.selectOne(any(QueryWrapper.class))).thenReturn(protocol);

        // When
        XiotDevProtocol result = protocolService.getOne(new QueryWrapper<XiotDevProtocol>().eq("name", "MQTT"));

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("MQTT", result.getName());
        verify(protocolMapper, times(1)).selectOne(any(QueryWrapper.class));
    }

    @Test
    void testGetOneWithThrowEx() {
        // Given
        when(protocolMapper.selectList(any(QueryWrapper.class))).thenReturn(new ArrayList<>());

        // When & Then
        // getOne方法在没有找到记录时默认返回null，而不是抛出异常
        XiotDevProtocol result = protocolService.getOne(new QueryWrapper<XiotDevProtocol>().eq("name", "MQTT"), false);
        assertNull(result);
        
        verify(protocolMapper, times(1)).selectList(any(QueryWrapper.class));
    }

    @Test
    void testGetPage() {
        // Given
        Page<XiotDevProtocol> page = new Page<>(1, 10);
        Page<XiotDevProtocol> resultPage = new Page<>();
        resultPage.setRecords(new ArrayList<>());
        resultPage.setTotal(0L);

        when(protocolMapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenReturn(resultPage);

        // When
        Page<XiotDevProtocol> result = protocolService.page(page, new QueryWrapper<XiotDevProtocol>().eq("name", "MQTT"));

        // Then
        assertNotNull(result);
        verify(protocolMapper, times(1)).selectPage(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testGetPageWithoutQueryWrapper() {
        // Given
        Page<XiotDevProtocol> page = new Page<>(1, 10);
        Page<XiotDevProtocol> resultPage = new Page<>();
        resultPage.setRecords(new ArrayList<>());
        resultPage.setTotal(0L);

        when(protocolMapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenReturn(resultPage);

        // When
        Page<XiotDevProtocol> result = protocolService.page(page);

        // Then
        assertNotNull(result);
        verify(protocolMapper, times(1)).selectPage(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void testCount() {
        // Given
        when(protocolMapper.selectCount(any(QueryWrapper.class))).thenReturn(5);

        // When
        long count = protocolService.count(new QueryWrapper<XiotDevProtocol>().eq("name", "MQTT"));

        // Then
        assertEquals(5L, count);
        verify(protocolMapper, times(1)).selectCount(any(QueryWrapper.class));
    }

    @Test
    void testCountWithoutQueryWrapper() {
        // Given
        when(protocolMapper.selectCount(any(QueryWrapper.class))).thenReturn(10);

        // When
        long count = protocolService.count();

        // Then
        assertEquals(10L, count);
        verify(protocolMapper, times(1)).selectCount(any(QueryWrapper.class));
    }

    @Test
    void testExist() {
        // Given
        when(protocolMapper.selectCount(any(QueryWrapper.class))).thenReturn(1);

        // When
        boolean exists = protocolService.count(new QueryWrapper<XiotDevProtocol>().eq("id", 1L)) > 0;

        // Then
        assertTrue(exists);
        verify(protocolMapper, times(1)).selectCount(any(QueryWrapper.class));
    }

    @Test
    void testList() {
        // Given
        List<XiotDevProtocol> protocols = new ArrayList<>();
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("MQTT");
        protocols.add(protocol);

        when(protocolMapper.selectList(any(QueryWrapper.class))).thenReturn(protocols);

        // When
        List<XiotDevProtocol> result = protocolService.list(new QueryWrapper<XiotDevProtocol>().eq("name", "MQTT"));

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("MQTT", result.get(0).getName());
        verify(protocolMapper, times(1)).selectList(any(QueryWrapper.class));
    }

    @Test
    void testListWithoutQueryWrapper() {
        // Given
        List<XiotDevProtocol> protocols = new ArrayList<>();
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("MQTT");
        protocols.add(protocol);

        when(protocolMapper.selectList(any(QueryWrapper.class))).thenReturn(protocols);

        // When
        List<XiotDevProtocol> result = protocolService.list();

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(protocolMapper, times(1)).selectList(any(QueryWrapper.class));
    }

    @Test
    void testListPage() {
        // Given
        Page<XiotDevProtocol> page = new Page<>(1, 10);
        List<XiotDevProtocol> protocols = new ArrayList<>();
        XiotDevProtocol protocol = new XiotDevProtocol();
        protocol.setId(1L);
        protocol.setName("MQTT");
        protocols.add(protocol);
        page.setRecords(protocols);

        when(protocolMapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenReturn(page);

        // When
        Page<XiotDevProtocol> resultPage = protocolService.page(new Page<XiotDevProtocol>(1, 10), new QueryWrapper<XiotDevProtocol>().eq("name", "MQTT"));
        List<XiotDevProtocol> result = resultPage.getRecords();

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("MQTT", result.get(0).getName());
        verify(protocolMapper, times(1)).selectPage(any(Page.class), any(QueryWrapper.class));
    }
}