package com.goodyear.xiot.access.dto;

import org.junit.Test;

import static org.junit.Assert.*;

public class PHDataTest {

    @Test
    public void testGettersAndSetters() {
        PHData phData = new PHData();
        
        // 设置测试值
        phData.setEquipment("testEquipment");
        phData.setWater_ph1(7.5);
        phData.setWater_ph2(8.0);
        phData.setDateTime("2023-01-01_10:00:00");
        phData.setE1HeadPres(100.0);
        phData.setE2HeadPres(101.0);
        phData.setE3HeadPres(102.0);
        phData.setE4HeadPres(103.0);
        phData.setE1Current(10.0);
        phData.setE2Current(11.0);
        phData.setE3Current(12.0);
        phData.setE4Current(13.0);
        phData.setLine_in_prod(123456789L);
        phData.setPcode("PCODE123");
        phData.setProd_speed_takeaway(50.0);
        phData.setWindupoh(25.0);
        phData.setWindupapproach(30.0);
        phData.setBlowoff2(35.0);
        phData.setCutting(40.0);
        phData.setDecline(45.0);
        phData.setCooling2(50.0);
        
        // 验证Getter方法
        assertEquals("testEquipment", phData.getEquipment());
        assertEquals(Double.valueOf(7.5), phData.getWater_ph1());
        assertEquals(Double.valueOf(8.0), phData.getWater_ph2());
        assertEquals("2023-01-01_10:00:00", phData.getDateTime());
        assertEquals(Double.valueOf(100.0), phData.getE1HeadPres());
        assertEquals(Double.valueOf(101.0), phData.getE2HeadPres());
        assertEquals(Double.valueOf(102.0), phData.getE3HeadPres());
        assertEquals(Double.valueOf(103.0), phData.getE4HeadPres());
        assertEquals(Double.valueOf(10.0), phData.getE1Current());
        assertEquals(Double.valueOf(11.0), phData.getE2Current());
        assertEquals(Double.valueOf(12.0), phData.getE3Current());
        assertEquals(Double.valueOf(13.0), phData.getE4Current());
        assertEquals(Long.valueOf(123456789L), phData.getLine_in_prod());
        assertEquals("PCODE123", phData.getPcode());
        assertEquals(Double.valueOf(50.0), phData.getProd_speed_takeaway());
        assertEquals(Double.valueOf(25.0), phData.getWindupoh());
        assertEquals(Double.valueOf(30.0), phData.getWindupapproach());
        assertEquals(Double.valueOf(35.0), phData.getBlowoff2());
        assertEquals(Double.valueOf(40.0), phData.getCutting());
        assertEquals(Double.valueOf(45.0), phData.getDecline());
        assertEquals(Double.valueOf(50.0), phData.getCooling2());
    }

    @Test
    public void testDefaultValues() {
        PHData phData = new PHData();
        
        // 验证默认值
        assertNull(phData.getEquipment());
        assertNull(phData.getWater_ph1());
        assertNull(phData.getWater_ph2());
        assertNull(phData.getDateTime());
        assertNull(phData.getE1HeadPres());
        assertNull(phData.getE2HeadPres());
        assertNull(phData.getE3HeadPres());
        assertNull(phData.getE4HeadPres());
        assertNull(phData.getE1Current());
        assertNull(phData.getE2Current());
        assertNull(phData.getE3Current());
        assertNull(phData.getE4Current());
        assertNull(phData.getLine_in_prod());
        assertNull(phData.getPcode());
        assertNull(phData.getProd_speed_takeaway());
        assertNull(phData.getWindupoh());
        assertNull(phData.getWindupapproach());
        assertNull(phData.getBlowoff2());
        assertNull(phData.getCutting());
        assertNull(phData.getDecline());
        assertNull(phData.getCooling2());
    }

    @Test
    public void testToString() {
        PHData phData = new PHData();
        phData.setEquipment("testEquipment");
        phData.setWater_ph1(7.5);
        
        // 验证toString不为空
        assertNotNull(phData.toString());
        assertTrue(phData.toString().contains("testEquipment"));
        assertTrue(phData.toString().contains("7.5"));
    }
}