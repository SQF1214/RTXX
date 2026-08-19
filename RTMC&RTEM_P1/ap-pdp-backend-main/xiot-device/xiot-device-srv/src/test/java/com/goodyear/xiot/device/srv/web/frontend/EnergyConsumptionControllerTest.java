package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.EnergyConsumption;
import com.goodyear.xiot.device.srv.mapper.EnergyConsumptionMapper;
import com.goodyear.xiot.device.srv.mapper.PmSettingMapper;
import com.goodyear.xiot.device.srv.service.EnergyConsumptionService;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnergyConsumptionControllerTest {

    @Mock
    private EnergyConsumptionService energyConsumptionService;

    @Mock
    private EnergyConsumptionMapper energyConsumptionMapper;

    @Mock
    private PmSettingMapper pmSettingMapper;

    @Mock
    private ElasticSearchUtil esUtil;

    @InjectMocks
    private EnergyConsumptionController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetEnergyConsumptionById() {
        // Given
        Long id = 1L;
        EnergyConsumption energyConsumption = new EnergyConsumption();
        energyConsumption.setId(id);
        energyConsumption.setType("1");
        
        when(energyConsumptionService.getById(id)).thenReturn(energyConsumption);

        // When
        R<EnergyConsumption> result = controller.getEnergyConsumptionById(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(id, result.getData().getId());
        assertEquals("1", result.getData().getType());
    }

    @Test
    void testDeleteEnergyConsumption() {
        // Given
        Long id = 1L;
        when(energyConsumptionService.removeById(id)).thenReturn(true);

        // When
        R result = controller.deleteEnergyConsumption(id);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        verify(energyConsumptionService, times(1)).removeById(id);
    }

    @Test
    void testPage() {
        // Given
        String search = "test";
        Long current = 1L;
        Long size = 10L;
        
        Page<EnergyConsumption> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        
        when(energyConsumptionMapper.pageEnergyConsumption(any(Page.class), anyString())).thenReturn(page);

        // When
        R<Page<EnergyConsumption>> result = controller.page(search, current, size);

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertEquals(current, result.getData().getCurrent());
        assertEquals(size, result.getData().getSize());
    }

    @Test
    void testGetEnergyData() {
        // Given
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("power", 100);
        resultMap.put("steam", 50);
        resultMap.put("compressionAir", 30);
        
        when(energyConsumptionMapper.pageEnergyConsumption(any(Page.class), anyString()))
                .thenReturn(new Page<>());

        // When
        R<Map<String, Object>> result = controller.getEnergyData();

        // Then
        assertNotNull(result);
        assertEquals(R.SUCCESS, result.getCode());
        assertNotNull(result.getData());
    }
}