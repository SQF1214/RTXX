package com.goodyear.xiot.alarm.srv.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AlarmControlTest {

    private AlarmControl alarmControl;

    @BeforeEach
    void setUp() {
        alarmControl = new AlarmControl();
    }

    @Test
    void testGetAndSetId() {
        Long id = 1L;
        alarmControl.setId(id);
        assertEquals(id, alarmControl.getId());
    }



    @Test
    void testPkVal() {
        Long id = 2L;
        alarmControl.setId(id);
        assertEquals(id, alarmControl.pkVal());
    }

    @Test
    void testEqualsAndHashCode() {
        AlarmControl control1 = new AlarmControl();
        control1.setId(1L);
        
        AlarmControl control2 = new AlarmControl();
        control2.setId(1L);
        
        AlarmControl control3 = new AlarmControl();
        control3.setId(2L);
        
        assertEquals(control1, control2);
        assertNotEquals(control1, control3);
        assertEquals(control1.hashCode(), control2.hashCode());
        assertNotEquals(control1.hashCode(), control3.hashCode());
    }

}