package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.goodyear.xiot.device.api.model.dto.XiotDevMapModelDto;
import com.goodyear.xiot.device.srv.entity.XiotDevMapModel;
import com.goodyear.xiot.device.srv.mapper.XiotDevMapModelMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionMapper;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevMapModelServiceImplImproveCoverageTest {

    @InjectMocks
    private XiotDevMapModelServiceImpl mapModelService;

    @Mock
    private XiotDevDeviceService deviceService;

    @Mock
    private XiotDevRegionDeviceMapper regionDeviceMapper;

    @Mock
    private IHisDataStoragePolicyUtil policyUtil;

    @Mock
    private XiotDevRegionMapper regionMapper;

    @Mock
    private XiotDevDeviceMapper deviceMapper;

    @Mock
    private ProdUtils prodUtils;

    @Mock
    private XiotDevMapModelMapper baseMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(mapModelService, baseMapper);

            // 设置其他字段
            ReflectionTestUtils.setField(mapModelService, "deviceService", deviceService);
            ReflectionTestUtils.setField(mapModelService, "regionDeviceMapper", regionDeviceMapper);
            ReflectionTestUtils.setField(mapModelService, "policyUtil", policyUtil);
            ReflectionTestUtils.setField(mapModelService, "regionMapper", regionMapper);
            ReflectionTestUtils.setField(mapModelService, "deviceMapper", deviceMapper);
            ReflectionTestUtils.setField(mapModelService, "prodUtils", prodUtils);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testGetDeviceModelByDevId() {
        // Given
        Long devId = 1L;
        List<XiotDevMapModel> expectedModels = new ArrayList<>();
        XiotDevMapModel model = new XiotDevMapModel();
        model.setDevId(devId);
        model.setSign("testSign");
        model.setName("testName");
        expectedModels.add(model);

        when(baseMapper.selectList(any(QueryWrapper.class))).thenReturn(expectedModels);

        // When
        List<XiotDevMapModel> result = mapModelService.getDeviceModelByDevId(devId);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(devId, result.get(0).getDevId());
        assertEquals("testSign", result.get(0).getSign());
        assertEquals("testName", result.get(0).getName());
        verify(baseMapper, times(1)).selectList(any(QueryWrapper.class));
    }

    @Test
    void testRemoveModelListByDevId() {
        // Given
        Long devId = 1L;
        when(baseMapper.delete(any(QueryWrapper.class))).thenReturn(1);

        // When
        mapModelService.removeModelListByDevId(devId);

        // Then
        verify(baseMapper, times(1)).delete(any(QueryWrapper.class));
    }
}