package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevServiceLogTest {

    @Test
    void testXiotDevServiceLogGettersAndSetters() {
        // Given
        XiotDevServiceLog serviceLog = new XiotDevServiceLog();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime completeTime = now.plusSeconds(10);

        // When
        serviceLog.setTraceId("trace-001");
        serviceLog.setTenantId(100L);
        serviceLog.setServiceSign("service-sign");
        serviceLog.setInputData("{\"param1\":\"value1\"}");
        serviceLog.setOutputData("{\"result\":\"success\"}");
        serviceLog.setType(2);
        serviceLog.setDevNo("DEV001");
        serviceLog.setProdNo("PROD001");
        serviceLog.setSrvType(1);
        serviceLog.setCreateBy(200L);
        serviceLog.setCreateTime(now);
        serviceLog.setCompleteTime(completeTime);
        serviceLog.setRemark("Test remark");

        // Then
        assertEquals("trace-001", serviceLog.getTraceId());
        assertEquals(100L, serviceLog.getTenantId());
        assertEquals("service-sign", serviceLog.getServiceSign());
        assertEquals("{\"param1\":\"value1\"}", serviceLog.getInputData());
        assertEquals("{\"result\":\"success\"}", serviceLog.getOutputData());
        assertEquals(2, serviceLog.getType());
        assertEquals("DEV001", serviceLog.getDevNo());
        assertEquals("PROD001", serviceLog.getProdNo());
        assertEquals(1, serviceLog.getSrvType());
        assertEquals(200L, serviceLog.getCreateBy());
        assertEquals(now, serviceLog.getCreateTime());
        assertEquals(completeTime, serviceLog.getCompleteTime());
        assertEquals("Test remark", serviceLog.getRemark());
    }

    @Test
    void testXiotDevServiceLogPkVal() {
        // Given
        XiotDevServiceLog serviceLog = new XiotDevServiceLog();
        serviceLog.setTraceId("trace-001");

        // When
        Serializable pkVal = serviceLog.pkVal();

        // Then
        assertEquals("trace-001", pkVal);
    }

    @Test
    void testXiotDevServiceLogDefaultValues() {
        // Given
        XiotDevServiceLog serviceLog = new XiotDevServiceLog();

        // When & Then
        assertNull(serviceLog.getTraceId());
        assertNull(serviceLog.getTenantId());
        assertNull(serviceLog.getServiceSign());
        assertNull(serviceLog.getInputData());
        assertNull(serviceLog.getOutputData());
        assertNull(serviceLog.getType());
        assertNull(serviceLog.getDevNo());
        assertNull(serviceLog.getProdNo());
        assertNull(serviceLog.getSrvType());
        assertNull(serviceLog.getCreateBy());
        assertNull(serviceLog.getCreateTime());
        assertNull(serviceLog.getCompleteTime());
        assertNull(serviceLog.getRemark());
    }
}