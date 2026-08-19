package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.PosTransAddVo;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevicePosTransfer;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevicePosTransferMapper;
import com.goodyear.xiot.device.srv.service.impl.XiotDevicePosTransferServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class XiotDevicePosTransferServiceImplImproveCoverageTest {

    @Mock
    private XiotDevicePosTransferMapper xiotDevicePosTransferMapper;

    @Mock
    private XiotDevDeviceMapper deviceMapper;

    @InjectMocks
    private XiotDevicePosTransferServiceImpl xiotDevicePosTransferService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(xiotDevicePosTransferService, "deviceMapper", deviceMapper);
        ReflectionTestUtils.setField(xiotDevicePosTransferService, "baseMapper", xiotDevicePosTransferMapper);
    }

    @Test
    void testServiceInstantiation() {
        // Given
        XiotDevicePosTransferServiceImpl service = new XiotDevicePosTransferServiceImpl();

        // Then
        assertNotNull(service);
        assertTrue(service instanceof ServiceImpl);
    }

    @Test
    void testServiceExtendsCorrectClasses() {
        // Given & When
        XiotDevicePosTransferServiceImpl service = new XiotDevicePosTransferServiceImpl();

        // Then
        assertTrue(service instanceof ServiceImpl);
        assertTrue(service instanceof XiotDevicePosTransferServiceImpl);
    }


    @Test
    void testCreateWithNonExistentDevice() {
        // Given
        PosTransAddVo addVo = new PosTransAddVo();
        addVo.setDevId(1L);
        addVo.setTargetPosId("2");
        addVo.setDescription("Test transfer");

        when(deviceMapper.selectById(1L)).thenReturn(null);

        // When
        R<XiotDevicePosTransfer> result = xiotDevicePosTransferService.create(addVo);

        // Then
        assertNotNull(result);
        assertEquals(R.FAIL, result.getCode());
        assertEquals("未找到指定的设备，无法进行迁移", result.getMsg());
        assertNull(result.getData());
        verify(deviceMapper, times(1)).selectById(1L);
        verify(xiotDevicePosTransferMapper, times(0)).insert(any(XiotDevicePosTransfer.class));
        verify(deviceMapper, times(0)).updateById(any(XiotDevDevice.class));
    }

    @Test
    void testCreateWithDeviceWithoutPosId() {
        // Given
        PosTransAddVo addVo = new PosTransAddVo();
        addVo.setDevId(1L);
        addVo.setTargetPosId("2");
        addVo.setDescription("Test transfer");

        XiotDevDevice device = new XiotDevDevice();
        device.setId(1L);
        device.setPosId(null); // No posId

        when(deviceMapper.selectById(1L)).thenReturn(device);

        // When
        R<XiotDevicePosTransfer> result = xiotDevicePosTransferService.create(addVo);

        // Then
        assertNotNull(result);
        assertEquals(R.FAIL, result.getCode());
        assertEquals("该设备未绑定点位信息，不需要进行迁移", result.getMsg());
        assertNull(result.getData());
        verify(deviceMapper, times(1)).selectById(1L);
        verify(xiotDevicePosTransferMapper, times(0)).insert(any(XiotDevicePosTransfer.class));
        verify(deviceMapper, times(0)).updateById(any(XiotDevDevice.class));
    }

    @Test
    void testCreateWithSameSourceAndTargetPosId() {
        // Given
        PosTransAddVo addVo = new PosTransAddVo();
        addVo.setDevId(1L);
        addVo.setTargetPosId("2");
        addVo.setDescription("Test transfer");

        XiotDevDevice device = new XiotDevDevice();
        device.setId(1L);
        device.setPosId("2"); // Same as targetPosId

        when(deviceMapper.selectById(1L)).thenReturn(device);

        // When
        R<XiotDevicePosTransfer> result = xiotDevicePosTransferService.create(addVo);

        // Then
        assertNotNull(result);
        assertEquals(R.FAIL, result.getCode());
        assertEquals("迁移前后点位相同，请检查", result.getMsg());
        assertNull(result.getData());
        verify(deviceMapper, times(1)).selectById(1L);
        verify(xiotDevicePosTransferMapper, times(0)).insert(any(XiotDevicePosTransfer.class));
        verify(deviceMapper, times(0)).updateById(any(XiotDevDevice.class));
    }
}