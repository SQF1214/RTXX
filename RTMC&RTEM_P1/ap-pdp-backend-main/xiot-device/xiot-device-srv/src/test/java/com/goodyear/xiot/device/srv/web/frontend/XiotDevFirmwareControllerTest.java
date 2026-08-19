package com.goodyear.xiot.device.srv.web.frontend;

import com.goodyear.xiot.device.srv.entity.XiotDevFirmware;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.service.XiotDevFirmwareService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.DevFirmwareAddVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevFirmwareControllerTest {

    @Mock
    private XiotDevFirmwareService firmwareService;

    @Mock
    private XiotDevProdService prodService;

    @Mock
    private ISystemRpcApi iSystemRpcApi;

    @InjectMocks
    private XiotDevFirmwareController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testAddFirmwareWithValidProdId() {
        // Given
        DevFirmwareAddVo addVo = new DevFirmwareAddVo();
        addVo.setProdId(1L);
        addVo.setVersion("1.0.0");

        XiotDevProd prod = new XiotDevProd();
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(1L);
        firmware.setProdId(1L);
        firmware.setVersion("1.0.0");

        when(prodService.getById(1L)).thenReturn(prod);
        when(firmwareService.save(any(XiotDevFirmware.class))).thenReturn(true);

        // When
        R<XiotDevFirmware> result = controller.addFirmware(addVo);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(1L, result.getData().getProdId());
        assertEquals("1.0.0", result.getData().getVersion());
    }

    @Test
    void testAddFirmwareWithInvalidProdId() {
        // Given
        DevFirmwareAddVo addVo = new DevFirmwareAddVo();
        addVo.setProdId(1L);

        when(prodService.getById(1L)).thenReturn(null);

        // When
        R<XiotDevFirmware> result = controller.addFirmware(addVo);

        // Then
        assertNotNull(result);
        assertEquals(R.FAIL, result.getCode());
        assertEquals("设备类型不存在无法上传", result.getMsg());
        assertNull(result.getData());
    }

    @Test
    void testListByProdId() {
        // Given
        Long prodId = 1L;
        XiotDevFirmware firmware1 = new XiotDevFirmware();
        firmware1.setId(1L);
        firmware1.setProdId(prodId);
        firmware1.setVersion("1.0.0");

        XiotDevFirmware firmware2 = new XiotDevFirmware();
        firmware2.setId(2L);
        firmware2.setProdId(prodId);
        firmware2.setVersion("2.0.0");

        List<XiotDevFirmware> firmwareList = Arrays.asList(firmware1, firmware2);
        when(firmwareService.list(any())).thenReturn(firmwareList);

        // When
        R<List<XiotDevFirmware>> result = controller.listByProdId(prodId);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(2, result.getData().size());
        assertEquals("1.0.0", result.getData().get(0).getVersion());
        assertEquals("2.0.0", result.getData().get(1).getVersion());
    }

    @Test
    void testDeleteById() throws IOException {
        // Given
        Long firmwareId = 1L;
        XiotDevFirmware firmware = new XiotDevFirmware();
        firmware.setId(firmwareId);
        firmware.setUrl("http://example.com/firmware.bin");

        when(firmwareService.getById(firmwareId)).thenReturn(firmware);

        // When
        R<Long> result = controller.deleteById(firmwareId);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertEquals(firmwareId, result.getData());
        verify(iSystemRpcApi).deleteFile("http://example.com/firmware.bin");
        verify(firmwareService).removeById(firmwareId);
    }

    @Test
    void testDeleteByIdWithNonExistentFirmware() throws IOException {
        // Given
        Long firmwareId = 1L;
        when(firmwareService.getById(firmwareId)).thenReturn(null);

        // When
        R<Long> result = controller.deleteById(firmwareId);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertEquals(firmwareId, result.getData());
        verify(iSystemRpcApi, never()).deleteFile(anyString());
        verify(firmwareService, never()).removeById(anyLong());
    }
}