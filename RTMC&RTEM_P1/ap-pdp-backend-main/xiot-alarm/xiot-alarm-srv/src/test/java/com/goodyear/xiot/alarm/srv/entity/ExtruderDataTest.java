package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import static org.junit.jupiter.api.Assertions.*;

/**
 * ExtruderData Tester.
 */
class ExtruderDataTest {

    private ExtruderData extruderData;

    @BeforeEach
    void setUp() {
        extruderData = new ExtruderData();
    }

    @Test
    void testGetAndSetId() {
        Long id = 1L;
        extruderData.setId(id);
        assertEquals(id, extruderData.getId());
    }

    @Test
    void testGetAndSetPcode() {
        String pcode = "PC-001";
        extruderData.setPcode(pcode);
        assertEquals(pcode, extruderData.getPcode());
    }

    @Test
    void testGetAndSetProdSpeedTakeaway() {
        String prodSpeedTakeaway = "100";
        extruderData.setProdSpeedTakeaway(prodSpeedTakeaway);
        assertEquals(prodSpeedTakeaway, extruderData.getProdSpeedTakeaway());
    }

    @Test
    void testGetAndSetDeviceNo() {
        String deviceNo = "DN-001";
        extruderData.setDeviceNo(deviceNo);
        assertEquals(deviceNo, extruderData.getDeviceNo());
    }

    @Test
    void testGetAndSetLineInProd() {
        String lineInProd = "1";
        extruderData.setLineInProd(lineInProd);
        assertEquals(lineInProd, extruderData.getLineInProd());
    }

    @Test
    void testGetAndSetSeconds() {
        Long seconds = 3600L;
        extruderData.setSeconds(seconds);
        assertEquals(seconds, extruderData.getSeconds());
    }

    @Test
    void testGetAndSetStartTime() {
        LocalDateTime startTime = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String startTimeStr = startTime.format(formatter);
        extruderData.setStartTime(startTimeStr);
        assertEquals(startTimeStr, extruderData.getStartTime());
    }

    @Test
    void testGetAndSetEndTime() {
        LocalDateTime endTime = LocalDateTime.now().plusHours(1);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String endTimeStr = endTime.format(formatter);
        extruderData.setEndTime(endTimeStr);
        assertEquals(endTimeStr, extruderData.getEndTime());
    }

    @Test
    void testGetAndSetProductNo() {
        String productNo = "PN-001";
        extruderData.setProductNo(productNo);
        assertEquals(productNo, extruderData.getProductNo());
    }

    @Test
    void testEqualsAndHashCode() {
        ExtruderData data1 = new ExtruderData();
        data1.setId(1L);
        
        ExtruderData data2 = new ExtruderData();
        data2.setId(1L);
        
        assertEquals(data1, data2);
        assertEquals(data1.hashCode(), data2.hashCode());
        
        data2.setId(2L);
        assertNotEquals(data1, data2);
        assertNotEquals(data1.hashCode(), data2.hashCode());
    }

    @Test
    void testToString() {
        ExtruderData data = new ExtruderData();
        data.setId(1L);
        data.setPcode("PC-001");
        data.setDeviceNo("DN-001");
        data.setStartTime("2025-10-22 14:10:46");
        data.setEndTime("2025-10-22 15:10:46");
        
        String toString = data.toString();
        assertNotNull(toString);
        assertTrue(toString.contains("ExtruderData"));
        assertTrue(toString.contains("id=1"));
    }
}