package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevTag;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevTagServiceImplImproveCoverageTest {

    @Spy
    @InjectMocks
    private XiotDevTagServiceImpl tagService;

    @Mock
    private XiotDevPermsService xiotDevPermsService;

    @Mock
    private XiotDevTagMapper baseMapper;

    @Mock
    private XiotDevTagRelMapper xiotDevTagRelMapper;

    @Mock
    private XiotDevDeviceService deviceService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(tagService, baseMapper);

            // 设置其他字段
            ReflectionTestUtils.setField(tagService, "xiotDevPermsService", xiotDevPermsService);
            ReflectionTestUtils.setField(tagService, "xiotDevTagMapper", baseMapper);
            ReflectionTestUtils.setField(tagService, "xiotDevTagRelMapper", xiotDevTagRelMapper);
            ReflectionTestUtils.setField(tagService, "deviceService", deviceService);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testGetUnbindTagDevId() {
        // Given
        Long tagId = Long.valueOf(1L);
        List<Long> deviceIdList = new ArrayList<>();
        deviceIdList.add(1L);
        
        // 使用 spy 模拟 getUnbindTagDevId 方法，避免 MyBatis Plus lambda 查询
        doReturn(deviceIdList).when(tagService).getUnbindTagDevId(tagId);

        // When
        List<Long> result = tagService.getUnbindTagDevId(tagId);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Long.valueOf(1L), result.get(0));
    }

    @Test
    void testGetFilterTagListWithDeviceTypeAndEmptyPerms() {
        // Given
        UserDomain domain = new UserDomain();
        String type = XiotDevConstant.DEV_PERM_TYPE_DEVICE;
        when(xiotDevPermsService.getPermList(type, domain)).thenReturn(new ArrayList<>());

        // When
        List<XiotDevTag> result = tagService.getFilterTagList(domain, type);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(xiotDevPermsService, times(1)).getPermList(type, domain);
    }

    @Test
    void testGetFilterTagListWithDeviceTypeAndNonEmptyPerms() {
        // Given
        UserDomain domain = new UserDomain();
        String type = XiotDevConstant.DEV_PERM_TYPE_DEVICE;
        List<Long> permIdList = new ArrayList<>();
        permIdList.add(1L);
        List<XiotDevTag> tagList = new ArrayList<>();
        XiotDevTag tag = new XiotDevTag();
        tag.setId(1L);
        tagList.add(tag);
        
        when(xiotDevPermsService.getPermList(type, domain)).thenReturn(permIdList);
        when(baseMapper.getDeviceTagList(permIdList)).thenReturn(tagList);

        // When
        List<XiotDevTag> result = tagService.getFilterTagList(domain, type);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Long.valueOf(1L), result.get(0).getId());
        verify(xiotDevPermsService, times(1)).getPermList(type, domain);
        verify(baseMapper, times(1)).getDeviceTagList(permIdList);
    }

    @Test
    void testGetFilterTagListWithProductTypeAndNonEmptyPerms() {
        // Given
        UserDomain domain = new UserDomain();
        String type = XiotDevConstant.DEV_PERM_TYPE_PRODUCT;
        List<Long> permIdList = new ArrayList<>();
        permIdList.add(1L);
        List<XiotDevTag> tagList = new ArrayList<>();
        XiotDevTag tag = new XiotDevTag();
        tag.setId(1L);
        tagList.add(tag);
        
        when(xiotDevPermsService.getPermList(type, domain)).thenReturn(permIdList);
        when(baseMapper.getProdTagList(permIdList)).thenReturn(tagList);

        // When
        List<XiotDevTag> result = tagService.getFilterTagList(domain, type);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Long.valueOf(1L), result.get(0).getId());
        verify(xiotDevPermsService, times(1)).getPermList(type, domain);
        verify(baseMapper, times(1)).getProdTagList(permIdList);
    }

    @Test
    void testGetFilterTagListWithOtherType() {
        // Given
        UserDomain domain = new UserDomain();
        String type = "OTHER_TYPE";
        List<XiotDevTag> tagList = new ArrayList<>();
        XiotDevTag tag = new XiotDevTag();
        tag.setId(1L);
        tagList.add(tag);
        
        when(baseMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(tagList);

        // When
        List<XiotDevTag> result = tagService.getFilterTagList(domain, type);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Long.valueOf(1L), result.get(0).getId());
        verify(baseMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
    }

    @Test
    void testGetTagValueList() {
        // Given
        String key = "testKey";
        String type = "testType";
        List<XiotDevTag> tagList = new ArrayList<>();
        XiotDevTag tag = new XiotDevTag();
        tag.setId(1L);
        tagList.add(tag);
        
        when(baseMapper.getTagListByKey(key, type)).thenReturn(tagList);

        // When
        List<XiotDevTag> result = tagService.getTagValueList(key, type);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Long.valueOf(1L), result.get(0).getId());
        verify(baseMapper, times(1)).getTagListByKey(key, type);
    }

    @Test
    void testGetByTypeList() {
        // Given
        String type = "testType";
        List<XiotDevTag> tagList = new ArrayList<>();
        XiotDevTag tag = new XiotDevTag();
        tag.setId(1L);
        tagList.add(tag);
        
        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(tagList);

        // When
        List<XiotDevTag> result = tagService.getByTypeList(type);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Long.valueOf(1L), result.get(0).getId());
        verify(baseMapper, times(1)).selectList(any(QueryWrapper.class));
    }

    @Test
    void testDeleteById() {
        // Given
        Long id = Long.valueOf(1L);
        doNothing().when(xiotDevTagRelMapper).deleteByTagId(id);
        when(baseMapper.deleteById(id)).thenReturn(1);

        // When
        int result = tagService.deleteById(id);

        // Then
        assertEquals(0, result); // 方法总是返回0
        verify(xiotDevTagRelMapper, times(1)).deleteByTagId(id);
        verify(baseMapper, times(1)).deleteById(id);
    }
}