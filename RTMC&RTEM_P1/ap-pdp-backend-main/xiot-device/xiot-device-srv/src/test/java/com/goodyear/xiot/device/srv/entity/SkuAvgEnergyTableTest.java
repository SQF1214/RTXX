package com.goodyear.xiot.device.srv.entity;

import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SkuAvgEnergyTableTest {

    @Test
    void testSkuAvgEnergyTableGettersAndSetters() {
        // Given
        SkuAvgEnergyTable table = new SkuAvgEnergyTable();
        BigDecimal energy = new BigDecimal("100.50");
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(30);

        // When
        table.setId(1);
        table.setSku("SKU123");
        table.setEnergy(energy);
        table.setMark("Mark1");
        table.setStartDate(startDate);
        table.setEndDate(endDate);

        // Then
        assertEquals(1, table.getId());
        assertEquals("SKU123", table.getSku());
        assertEquals(energy, table.getEnergy());
        assertEquals("Mark1", table.getMark());
        assertEquals(startDate, table.getStartDate());
        assertEquals(endDate, table.getEndDate());
    }

    @Test
    void testSkuAvgEnergyTableDefaultValues() {
        // Given
        SkuAvgEnergyTable table = new SkuAvgEnergyTable();

        // When & Then
        assertNull(table.getId());
        assertNull(table.getSku());
        assertNull(table.getEnergy());
        assertNull(table.getMark());
        assertNull(table.getStartDate());
        assertNull(table.getEndDate());
    }
}