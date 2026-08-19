package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.vo.ProdAddVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.emq.service.MqttUserService;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.entity.XiotDevProdType;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdMapper;
import com.goodyear.xiot.device.srv.service.XiotDevProdModelService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevTagRelService;
import com.goodyear.xiot.device.srv.service.XiotDevProdTypeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevProdServiceImplImproveCoverageTest {

    @InjectMocks
    private XiotDevProdServiceImpl prodService;

    @Mock
    private XiotDevProdMapper prodMapper;

    @Mock
    private XiotDevProdModelService prodModelService;

    @Mock
    private XiotDevPermsService permsService;

    @Mock
    private XiotDevDeviceMapper devDeviceMapper;

    @Mock
    private XiotDevTagRelService tagRelService;

    @Mock
    private MqttUserService mqttUserService;

    @Mock
    private XiotDevProdTypeService prodTypeService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        try {
            // 设置baseMapper字段
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(prodService, prodMapper);
            
            // 设置其他字段
            ReflectionTestUtils.setField(prodService, "prodMapper", prodMapper);
            ReflectionTestUtils.setField(prodService, "prodModelService", prodModelService);
            ReflectionTestUtils.setField(prodService, "permsService", permsService);
            ReflectionTestUtils.setField(prodService, "devDeviceMapper", devDeviceMapper);
            ReflectionTestUtils.setField(prodService, "tagRelService", tagRelService);
            ReflectionTestUtils.setField(prodService, "mqttUserService", mqttUserService);
            ReflectionTestUtils.setField(prodService, "prodTypeService", prodTypeService);
        } catch (Exception e) {
            fail("Failed to set up field mocks: " + e.getMessage());
        }
    }

    @Test
    void testValidateProdNameAndNoWithNoDuplicates() {
        // Given
        String prodName = "Test Product";
        String prodNo = "TP001";
        when(prodMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0);

        // When & Then
        assertDoesNotThrow(() -> {
            // Use reflection to test private method
            java.lang.reflect.Method validateMethod = XiotDevProdServiceImpl.class.getDeclaredMethod(
                    "validateProdNameAndNo", String.class, String.class);
            validateMethod.setAccessible(true);
            validateMethod.invoke(prodService, prodName, prodNo);
        });
    }

    @Test
    void testValidateProdNameAndNoWithDuplicates() {
        // Given
        String prodName = "Test Product";
        String prodNo = "TP001";
        when(prodMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1);

        // When & Then
        Exception exception = assertThrows(Exception.class, () -> { //NOSONAR
            // Use reflection to test private method
            java.lang.reflect.Method validateMethod = XiotDevProdServiceImpl.class.getDeclaredMethod(
                    "validateProdNameAndNo", String.class, String.class);
            validateMethod.setAccessible(true);
            validateMethod.invoke(prodService, prodName, prodNo);
        });

        // Check that it's caused by the assertion error
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
        assertEquals("产品已被添加，存在编码或名称重复", exception.getCause().getMessage());
    }

    @Test
    void testValidateProdTypeWithValidType() {
        // Given
        Long prodTypeId = 1L;
        when(prodTypeService.count(any(LambdaQueryWrapper.class))).thenReturn(1);

        // When & Then
        assertDoesNotThrow(() -> {
            // Use reflection to test private method
            java.lang.reflect.Method validateMethod = XiotDevProdServiceImpl.class.getDeclaredMethod(
                    "validateProdType", Long.class);
            validateMethod.setAccessible(true);
            validateMethod.invoke(prodService, prodTypeId);
        });
    }

    @Test
    void testValidateProdTypeWithInvalidType() {
        // Given
        Long prodTypeId = 1L;
        when(prodTypeService.count(any(LambdaQueryWrapper.class))).thenReturn(0);

        // When & Then
        Exception exception = assertThrows(Exception.class, () -> { //NOSONAR
            // Use reflection to test private method
            java.lang.reflect.Method validateMethod = XiotDevProdServiceImpl.class.getDeclaredMethod(
                    "validateProdType", Long.class);
            validateMethod.setAccessible(true);
            validateMethod.invoke(prodService, prodTypeId);
        });

        // Check that it's caused by the assertion error
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
        assertEquals("产品品类不存在或非具体产品品类", exception.getCause().getMessage());
    }

    @Test
    void testDeleteProductWithDevices() {
        // Given
        Long prodId = 1L;
        
        when(devDeviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1);

        // When & Then
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            prodService.deleteProduct(prodId);
        });
        
        assertEquals("删除产品失败：产品下存在设备无法删除", exception.getMessage());
    }

    @Test
    void testGetPage() {
        // Given
        Page<XiotDevProdDto> page = new Page<>();
        page.setRecords(new ArrayList<>());
        page.setSize(10);
        page.setCurrent(1);
        
        Wrapper<XiotDevProd> qw = new QueryWrapper<>();
        
        when(prodMapper.getPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
        when(devDeviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0);

        // When
        Page<XiotDevProdVo> result = prodService.getPage(page, qw);

        // Then
        assertNotNull(result);
        assertEquals(10, result.getSize());
        assertEquals(1, result.getCurrent());
    }

    @Test
    void testFindById() {
        // Given
        Long id = 1L;
        XiotDevProdDto prodDto = new XiotDevProdDto();
        prodDto.setProdId(id);
        prodDto.setProdName("Test Product");
        
        when(prodMapper.findById(id)).thenReturn(prodDto);

        // When
        XiotDevProdDto result = prodService.findById(id);

        // Then
        assertNotNull(result);
        assertEquals(id, result.getProdId());
        assertEquals("Test Product", result.getProdName());
        verify(prodMapper, times(1)).findById(id);
    }

    @Test
    void testFindByNo() {
        // Given
        String prodNo = "TP001";
        XiotDevProdDto prodDto = new XiotDevProdDto();
        prodDto.setProdNo(prodNo);
        prodDto.setProdName("Test Product");
        
        when(prodMapper.findByNo(prodNo)).thenReturn(prodDto);

        // When
        XiotDevProdDto result = prodService.findByNo(prodNo);

        // Then
        assertNotNull(result);
        assertEquals(prodNo, result.getProdNo());
        assertEquals("Test Product", result.getProdName());
        verify(prodMapper, times(1)).findByNo(prodNo);
    }
}