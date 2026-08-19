package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.EnergyConsumption;
import org.junit.jupiter.api.Test;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.*;

class EnergyConsumptionTest {

    @Test
    void testEnergyConsumptionGettersAndSetters() {
        // Given
        EnergyConsumption energyConsumption = new EnergyConsumption();

        // When
        energyConsumption.setId(1L);
        energyConsumption.setType("1");
        energyConsumption.setConsumption(100.0);
        energyConsumption.setCoefficient(1.5);

        // Then
        assertEquals(1L, energyConsumption.getId());
        assertEquals("1", energyConsumption.getType());
        assertEquals(100.0, energyConsumption.getConsumption());
        assertEquals(1.5, energyConsumption.getCoefficient());
    }

    @Test
    void testEnergyConsumptionPkVal() {
        // Given
        EnergyConsumption energyConsumption = new EnergyConsumption();
        energyConsumption.setId(1L);

        // When
        Serializable pkVal = energyConsumption.pkVal();

        // Then
        assertEquals(1L, pkVal);
    }

    @Test
    void testEnergyConsumptionDefaultValues() {
        // Given
        EnergyConsumption energyConsumption = new EnergyConsumption();

        // When & Then
        assertNull(energyConsumption.getId());
        assertNull(energyConsumption.getType());
        assertNull(energyConsumption.getConsumption());
        assertNull(energyConsumption.getCoefficient());
    }
}