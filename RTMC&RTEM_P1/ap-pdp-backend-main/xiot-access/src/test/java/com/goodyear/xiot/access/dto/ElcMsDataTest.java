package com.goodyear.xiot.access.dto;

import org.junit.Test;

import static org.junit.Assert.*;

public class ElcMsDataTest {

    @Test
    public void testGettersAndSetters() {
        ElcMsData elcMsData = new ElcMsData();
        
        // 设置测试值
        elcMsData.setEquipment("testEquipment");
        elcMsData.setBatchNum(123);
        elcMsData.setChargeTime(100.5);
        elcMsData.setDischargeTime(200.5);
        elcMsData.setMixerPower(50.5);
        elcMsData.setCompoundName("Compound123");
        elcMsData.setCompoundRev(1);
        elcMsData.setRunNum(456L);
        elcMsData.setTimestamp(789L);
        elcMsData.setBatchEnergy(300.5);
        
        // 验证Getter方法
        assertEquals("testEquipment", elcMsData.getEquipment());
        assertEquals(Integer.valueOf(123), elcMsData.getBatchNum());
        assertEquals(Double.valueOf(100.5), elcMsData.getChargeTime());
        assertEquals(Double.valueOf(200.5), elcMsData.getDischargeTime());
        assertEquals(Double.valueOf(50.5), elcMsData.getMixerPower());
        assertEquals("Compound123", elcMsData.getCompoundName());
        assertEquals(Integer.valueOf(1), elcMsData.getCompoundRev());
        assertEquals(Long.valueOf(456L), elcMsData.getRunNum());
        assertEquals(Long.valueOf(789L), elcMsData.getTimestamp());
        assertEquals(Double.valueOf(300.5), elcMsData.getBatchEnergy());
    }

    @Test
    public void testDefaultValues() {
        ElcMsData elcMsData = new ElcMsData();
        
        // 验证默认值
        assertNull(elcMsData.getEquipment());
        assertNull(elcMsData.getBatchNum());
        assertNull(elcMsData.getChargeTime());
        assertNull(elcMsData.getDischargeTime());
        assertNull(elcMsData.getMixerPower());
        assertNull(elcMsData.getCompoundName());
        assertNull(elcMsData.getCompoundRev());
        assertNull(elcMsData.getRunNum());
        assertNull(elcMsData.getTimestamp());
        assertNull(elcMsData.getBatchEnergy());
    }

    @Test
    public void testToString() {
        ElcMsData elcMsData = new ElcMsData();
        elcMsData.setEquipment("testEquipment");
        elcMsData.setCompoundName("Compound123");
        
        // 验证toString不为空
        assertNotNull(elcMsData.toString());
        assertTrue(elcMsData.toString().contains("testEquipment"));
        assertTrue(elcMsData.toString().contains("Compound123"));
    }
}