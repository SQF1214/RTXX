package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * AlarmConfigurationDetails Tester.
 */
class AlarmConfigurationDetailsTest {

    private AlarmConfigurationDetails alarmConfigurationDetails;

    @BeforeEach
    void setUp() {
        alarmConfigurationDetails = new AlarmConfigurationDetails();
    }

    @Test
    void testGetAndSetId() {
        Long id = 1L;
        alarmConfigurationDetails.setId(id);
        assertEquals(id, alarmConfigurationDetails.getId());
    }

    @Test
    void testGetAndSetAlarmConId() {
        Long alarmConId = 100L;
        alarmConfigurationDetails.setAlarmConId(alarmConId);
        assertEquals(alarmConId, alarmConfigurationDetails.getAlarmConId());
    }

    @Test
    void testGetAndSetSensorId() {
        String sensorId = "sensor-001";
        alarmConfigurationDetails.setSensorId(sensorId);
        assertEquals(sensorId, alarmConfigurationDetails.getSensorId());
    }

    @Test
    void testGetAndSetDataPointId() {
        String dataPointId = "data-point-001";
        alarmConfigurationDetails.setDataPointId(dataPointId);
        assertEquals(dataPointId, alarmConfigurationDetails.getDataPointId());
    }

    @Test
    void testGetAndSetTrend() {
        String trend = ">";
        alarmConfigurationDetails.setTrend(trend);
        assertEquals(trend, alarmConfigurationDetails.getTrend());
    }

    @Test
    void testGetAndSetThreshold() {
        String threshold = "80";
        alarmConfigurationDetails.setThreshold(threshold);
        assertEquals(threshold, alarmConfigurationDetails.getThreshold());
    }

    @Test
    void testGetAndSetThreshold2() {
        String threshold2 = "90";
        alarmConfigurationDetails.setThreshold2(threshold2);
        assertEquals(threshold2, alarmConfigurationDetails.getThreshold2());
    }

    @Test
    void testGetAndSetBaseLine() {
        String baseLine = "50";
        alarmConfigurationDetails.setBaseLine(baseLine);
        assertEquals(baseLine, alarmConfigurationDetails.getBaseLine());
    }

    @Test
    void testGetAndSetLevel() {
        String level = "1";
        alarmConfigurationDetails.setLevel(level);
        assertEquals(level, alarmConfigurationDetails.getLevel());
    }

    @Test
    void testPkVal() {
        Long id = 1L;
        alarmConfigurationDetails.setId(id);
        assertEquals(id, alarmConfigurationDetails.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmConfigurationDetails details1 = new AlarmConfigurationDetails();
        details1.setId(1L);
        
        AlarmConfigurationDetails details2 = new AlarmConfigurationDetails();
        details2.setId(1L);
        
        assertEquals(details1, details2);
        assertEquals(details1.hashCode(), details2.hashCode());
        
        details2.setId(2L);
        assertNotEquals(details1, details2);
        assertNotEquals(details1.hashCode(), details2.hashCode());
    }

    @Test
    void testToString() {
        AlarmConfigurationDetails details = new AlarmConfigurationDetails();
        details.setId(1L);
        details.setAlarmConId(100L);
        details.setSensorId("sensor-001");
        
        String toString = details.toString();
        assertNotNull(toString);
        assertTrue(toString.contains("AlarmConfigurationDetails"));
        assertTrue(toString.contains("id=1"));
    }
}