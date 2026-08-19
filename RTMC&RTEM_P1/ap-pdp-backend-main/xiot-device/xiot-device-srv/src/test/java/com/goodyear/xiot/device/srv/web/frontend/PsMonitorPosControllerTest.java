package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.api.model.vo.PosMonitorAddVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPosVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PsMonitorPosControllerTest {

    @Mock
    private PsMonitorPosService posService;

    @Mock
    private PsMonitorPosMapper posMapper;

    @Mock
    private XiotDevDeviceMapper deviceMapper;

    @Mock
    private PsMonitorRangeService rangeService;

    @InjectMocks
    private PsMonitorPosController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

//    @Test
//    void testPage() {
//        // Given
//        Page<PsMonitorPos> page = new Page<>();
//        PsMonitorPageReqVo reqVo = new PsMonitorPageReqVo();
//
//        when(posService.page(any(Page.class), any(PsMonitorPageReqVo.class))).thenReturn(page);
//
//        // When
//        R<Page<PsMonitorPosVo>> result = controller.page(page, reqVo);
//
//        // Then
//        assertNotNull(result);
//        assertEquals(R.SUCCESS, result.getCode());
//        assertNotNull(result.getData());
//    }

    /*
    @Test
    void testAdd() {
        // Given
        PosMonitorAddVo addVo = new PosMonitorAddVo();
        addVo.setPosId("POS001");
        addVo.setMonitorRangeId(1L);

        PsMonitorRange range = new PsMonitorRange();
        when(rangeService.getById(1L)).thenReturn(range);

        // When
        R<PsMonitorPos> result = controller.add(addVo);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
    }
    */

    @Test
    void testDetail() {
        // Given
        String id = "POS001";
        PsMonitorPos pos = new PsMonitorPos();
        pos.setPosId(id);

        when(posService.getById(id)).thenReturn(pos);

        // When
        R<PsMonitorPosVo> result = controller.detail(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(id, result.getData().getPosId());
    }

    @Test
    void testDeleteWithNoDevices() {
        // Given
        String id = "POS001";
        List<XiotDevDevice> devices = new ArrayList<>();
        when(deviceMapper.selectList(any())).thenReturn(devices);

        // When
        R<String> result = controller.delete(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertEquals(id, result.getData());
        assertEquals("删除成功", result.getMsg());
        verify(posService, times(1)).removeById(id);
    }

    @Test
    void testDeleteWithDevices() {
        // Given
        String id = "POS001";
        List<XiotDevDevice> devices = new ArrayList<>();
        devices.add(new XiotDevDevice());
        when(deviceMapper.selectList(any())).thenReturn(devices);

        // When
        R<String> result = controller.delete(id);

        // Then
        assertNotNull(result);
        assertEquals(R.FAIL, result.getCode());
        assertEquals(id, result.getData());
        assertEquals("存在绑定设备，无法删除该点位信息", result.getMsg());
        verify(posService, never()).removeById(id);
    }

    /*
    @Test
    void testImportDevs() throws IOException {
        // Given
        MultipartFile file = mock(MultipartFile.class);
        List<PsMonitorPos> posList = new ArrayList<>();
        PsMonitorPos pos = new PsMonitorPos();
        pos.setPosId("POS001");
        posList.add(pos);

        when(file.getInputStream()).thenReturn(mock(java.io.InputStream.class));
        // Note: We can't easily mock the static method DeviceUtils.importPos, 
        // so we'll skip detailed testing of this method

        // When
        R<List<PsMonitorPos>> result = controller.importDevs(file);

        // Then
        assertNotNull(result);
    }
    */
}