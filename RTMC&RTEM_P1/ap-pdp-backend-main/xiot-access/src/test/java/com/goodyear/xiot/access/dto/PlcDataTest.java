package com.goodyear.xiot.access.dto;

import org.junit.Test;

import static org.junit.Assert.*;

public class PlcDataTest {

    @Test
    public void testGettersAndSetters() {
        PlcData plcData = new PlcData();
        
        // 设置测试值
        plcData.setStockTempLaydown(25.5);
        plcData.setStockTempTakeaway(30.5);
        plcData.setTimestamp(123456789L);
        
        // 验证Getter方法
        assertEquals(Double.valueOf(25.5), plcData.getStockTempLaydown());
        assertEquals(Double.valueOf(30.5), plcData.getStockTempTakeaway());
        assertEquals(Long.valueOf(123456789L), plcData.getTimestamp());
    }

    @Test
    public void testDefaultValues() {
        PlcData plcData = new PlcData();
        
        // 验证默认值
        assertNull(plcData.getStockTempLaydown());
        assertNull(plcData.getStockTempTakeaway());
        assertNull(plcData.getTimestamp());
    }

    @Test
    public void testToString() {
        PlcData plcData = new PlcData();
        plcData.setStockTempLaydown(25.5);
        plcData.setTimestamp(123456789L);
        
        // 验证toString不为空
        assertNotNull(plcData.toString());
        assertTrue(plcData.toString().contains("25.5"));
        assertTrue(plcData.toString().contains("123456789"));
    }
}