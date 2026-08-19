package com.goodyear.xiot.device.srv.util;

import com.goodyear.xiot.device.srv.base.constant.HistoryEnum;
import com.goodyear.xiot.device.srv.util.DeviceUtils.ExportDto;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DeviceUtilsTest {

    @Test
    void testExportDtoConstructor() {
        // Given
        LocalDate start = LocalDate.of(2023, 1, 1);
        LocalDate end = LocalDate.of(2023, 12, 31);
        HistoryEnum historyEnum = HistoryEnum.DAY;

        // When
        ExportDto exportDto = new ExportDto(start, end, historyEnum);

        // Then
        assertNotNull(exportDto);
        assertEquals(start, exportDto.getStart());
        assertEquals(end, exportDto.getEnd());
        assertEquals(historyEnum, exportDto.getHistoryEnum());
    }

    @Test
    void testPrivateConstructorThrowsException() throws NoSuchMethodException {
        // Given
        Constructor<DeviceUtils> constructor = DeviceUtils.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        // When & Then
        assertThrows(InvocationTargetException.class, () -> {
            constructor.newInstance();
        });
    }
}