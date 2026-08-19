package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.XiotDevRegionDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevRegionVo;
import com.goodyear.xiot.device.srv.entity.XiotDevRegion;
import com.goodyear.xiot.device.srv.entity.XiotDevRegionDevice;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionMapper;
import com.goodyear.xiot.device.srv.service.XiotDevRegionService;
import com.goodyear.xiot.device.srv.util.PageUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevRegionServiceImplImproveCoverageTest {

    @InjectMocks
    private XiotDevRegionServiceImpl regionService;

    @Mock
    private XiotDevRegionMapper baseMapper;

    @Mock
    private XiotDevRegionDeviceMapper regionDeviceMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(regionService, baseMapper);

            // 设置其他字段
            ReflectionTestUtils.setField(regionService, "regionDeviceMapper", regionDeviceMapper);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testGetPage() {
        // Given
        Page<XiotDevRegionDto> page = new Page<>();
        page.setCurrent(1);
        page.setSize(10);
        
        List<XiotDevRegionDto> records = new ArrayList<>();
        XiotDevRegionDto regionDto = new XiotDevRegionDto();
        regionDto.setRegionId(1L);
        regionDto.setRegionName("Test Region");
        records.add(regionDto);
        page.setRecords(records);
        
        Wrapper<XiotDevRegion> qw = Mockito.mock(Wrapper.class);
        
        when(baseMapper.getPage(any(Page.class), any(Wrapper.class))).thenReturn(page);

        // When
        Page<XiotDevRegionVo> result = regionService.getPage(page, qw);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getCurrent());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getRecords().size());
        assertEquals("Test Region", result.getRecords().get(0).getRegionName());
        verify(baseMapper, times(1)).getPage(any(Page.class), any(Wrapper.class));
    }

    @Test
    void testDeleteRegionWithNoDevices() {
        // Given
        Long regionId = 1L;
        when(regionDeviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0);
        when(baseMapper.deleteById(regionId)).thenReturn(1);

        // When
        assertDoesNotThrow(() -> regionService.deleteRegion(regionId));

        // Then
        verify(regionDeviceMapper, times(1)).selectCount(any(LambdaQueryWrapper.class));
        verify(baseMapper, times(1)).deleteById(regionId);
    }

    @Test
    void testDeleteRegionWithDevices() {
        // Given
        Long regionId = 1L;
        when(regionDeviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1);

        // When & Then
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            regionService.deleteRegion(regionId);
        });

        String expectedMessage = "删除区域失败：区域下存在绑定设备无法删除";
        String actualMessage = exception.getMessage();

        assertTrue(actualMessage.contains(expectedMessage));
        verify(regionDeviceMapper, times(1)).selectCount(any(LambdaQueryWrapper.class));
        verify(baseMapper, never()).deleteById(anyLong());
    }
}