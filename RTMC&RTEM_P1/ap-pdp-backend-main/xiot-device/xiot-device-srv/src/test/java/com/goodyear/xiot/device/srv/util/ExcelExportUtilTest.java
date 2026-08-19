package com.goodyear.xiot.device.srv.util;

import com.goodyear.xiot.base.dto.R;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ExcelExportUtilTest {

    @Test
    void testConvertObjectToMap() {
        // Given
        TestObject testObject = new TestObject();
        testObject.setId(1L);
        testObject.setName("Test Name");
        testObject.setValue(100.5);

        // When
        Map<String, Object> result = ExcelExportUtil.convertObjectToMap(testObject);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.get("id"));
        assertEquals("Test Name", result.get("name"));
        assertEquals(100.5, result.get("value"));
        assertFalse(result.containsKey("class"));
    }

    @Test
    void testConvertObjectToMapWithNullObject() {
        // When
        Map<String, Object> result = ExcelExportUtil.convertObjectToMap(null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testConvertToMapListWithList() {
        // Given
        List<TestObject> testList = new ArrayList<>();
        TestObject obj1 = new TestObject();
        obj1.setId(1L);
        obj1.setName("Object 1");
        obj1.setValue(10.0);
        testList.add(obj1);

        TestObject obj2 = new TestObject();
        obj2.setId(2L);
        obj2.setName("Object 2");
        obj2.setValue(20.0);
        testList.add(obj2);

        // When
        List<Map<String, Object>> result = ExcelExportUtil.convertToMapList(testList);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).get("id"));
        assertEquals("Object 2", result.get(1).get("name"));
    }

    @Test
    void testConvertToMapListWithSingleObject() {
        // Given
        TestObject testObject = new TestObject();
        testObject.setId(1L);
        testObject.setName("Single Object");
        testObject.setValue(50.0);

        // When
        List<Map<String, Object>> result = ExcelExportUtil.convertToMapList(testObject);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).get("id"));
        assertEquals("Single Object", result.get(0).get("name"));
    }

    @Test
    void testConvertToMapListWithNullObject() {
        // When
        List<Map<String, Object>> result = ExcelExportUtil.convertToMapList(null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testExtractDataList() {
        // Given
        Map<String, Object> dataMap = new HashMap<>();
        List<Map<String, Object>> chartData = new ArrayList<>();
        Map<String, Object> dataEntry = new HashMap<>();
        dataEntry.put("key1", "value1");
        chartData.add(dataEntry);
        dataMap.put("chartData", chartData);

        R<Map<String, Object>> response = new R<>();
        response.setData(dataMap);

        // When
        List<Map<String, Object>> result = ExcelExportUtil.extractDataList(response);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("value1", result.get(0).get("key1"));
    }

    @Test
    void testExtractDataListWithNullResponse() {
        // When
        List<Map<String, Object>> result = ExcelExportUtil.extractDataList(null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testExtractDataListWithNullData() {
        // Given
        R<Map<String, Object>> response = new R<>();
        response.setData(null);

        // When
        List<Map<String, Object>> result = ExcelExportUtil.extractDataList(response);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Helper class for testing
    public static class TestObject {
        private Long id;
        private String name;
        private Double value;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Double getValue() {
            return value;
        }

        public void setValue(Double value) {
            this.value = value;
        }
    }
}